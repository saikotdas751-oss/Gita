# Gita (Phases 1-2)
Push to GitHub, open Actions > Android APK, and download the artifact.

Scripture is pending: assets/verses.json is empty. Add verified, licensed records with
chapter, verse, sanskrit, pronunciation, translation, explanation, source, license,
then run `python3 scripts/validate.py <file>`. After first install, clear app data to re-seed a changed file.

Not yet done: Gradle wrapper, splash, tests,
mantras, quotes, wallpapers, Firebase, admin web.

## Phases 3-4: mantras, quotes, admin
1. Create a Firebase project, enable Firestore and Email/Password sign-in, and create one user.
2. Put that user's UID in firebase/firestore.rules and admin-web/.env (copy .env.example).
3. Set PROJECT_ID in Devotion.kt.
4. In admin-web: `npm install && npm run build`, then from the root: `firebase deploy`.
Still pending: wallpapers, other admin managers, audit logs, App Check, automatic sync, tests.
