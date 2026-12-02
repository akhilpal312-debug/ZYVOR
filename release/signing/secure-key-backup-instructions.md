# ZYVOR release key — backup and handling

> **This directory is private.** `release/signing/` and `*.jks` are listed in `.gitignore`.
> Never upload the keystore, its passwords, or this directory to GitHub, Drive, chat, a website, or
> any build log. If the key leaks, anyone can publish a “ZYVOR update” that Android will accept.

## 1. Identity of the release key

| Property | Value |
|---|---|
| File | `release/signing/zyvor-release.jks` |
| Format | PKCS12 |
| Key algorithm | RSA 4096 |
| Signature algorithm | SHA384withRSA |
| Key alias | `zyvor` |
| Distinguished name | `CN=ZYVOR, OU=Akhil Pal, O=ZYVOR, L=India, C=IN` |
| Validity | 2026-12-01 → 2054-04-18 |
| Certificate SHA-256 | `53a8e94efc6ec76d5e4191236036ec082f4b410ef82bafcc2e8f98266f248f2d` |
| Certificate SHA-1 | `f58458e77bae10e51bfd692f508968f0b9c667c4` |
| Certificate MD5 | `df63b62ac1b923c0400e39cf9af64be1` |

The store password and key password are held in `android-source/keystore.properties`, which is also
gitignored. **They are not repeated in this document on purpose** — a file that contains both the
keystore and its password is a single point of failure.

## 2. Why the key matters

Android only accepts an update when it is signed by the *same* certificate as the installed app. This
key is the app's identity for its whole life:

* lose it → you can never update the installed base again;
* leak it → a third party can sign malware that Android will install as an update;
* replace it → every user must uninstall and reinstall, losing all local data.

There is no recovery mechanism and no “reset”. Treat the `.jks` like a passport.

## 3. Backup procedure (do this once, then annually)

1. **Create an encrypted backup archive** on an offline machine:

   ```bash
   # encrypt the keystore with a long passphrase (different from the store password)
   openssl enc -aes-256-cbc -pbkdf2 -iter 200000 -in zyvor-release.jks -out zyvor-release.jks.enc
   ```

   Also store the passwords in a password manager entry named “ZYVOR release key”.
2. **Store three copies in different places**:
   * the encrypted `.jks.enc` + password entry in your password manager's file storage;
   * a USB stick kept offline (not in the phone, not only on the build laptop);
   * a sealed printed copy of the password (paper backup) in a safe place.
3. **Do not** store the keystore in the Git repository, a synced Drive folder, an email draft, or a
   public CI artefact.
4. **Verify the backup** by restoring it into a scratch directory and running:

   ```bash
   keytool -list -v -keystore restored.jks -alias zyvor
   # fingerprint must be 53:A8:E9:4E:...:8F:2D
   ```

   A backup you have never restored is not a backup.

## 4. CI / automation

Supply the key through secrets, never through files in the repo:

```bash
export ZYVOR_KEYSTORE_FILE=/secure/zyvor-release.jks
export ZYVOR_KEYSTORE_PASSWORD=...   # from the CI secret store
export ZYVOR_KEY_ALIAS=zyvor
export ZYVOR_KEY_PASSWORD=...
./gradlew :app:assembleRelease
```

Use a base64‑encoded secret only if your CI cannot mount files; decode it to a temp path inside the
job and delete it in an `always()` step. Rotate CI tokens, never the app key.

## 5. If the key is compromised

1. Revoke publishing access (Play Console, GitHub releases, any distribution channel).
2. Publish a warning to users — any build signed with the leaked key must be treated as hostile.
3. Ship a final legitimate update signed with the old key if you still can (it can mark itself as
   superseded), then migrate users to a new application ID (`com.akhilpal.zyvor2`) with an in-app
   export/import of watchlist and history.
4. Do **not** simply generate a new `.jks` for the same application ID: Android will reject it.
