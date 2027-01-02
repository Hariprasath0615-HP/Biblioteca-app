# Deploy Bibliotica game functions

The Android app now calls two trusted Firebase callable functions:
- `hatchStarterEgg`: server-rolls and creates the starter companion after the 140-tap requirement.
- `hatchPurchasedEgg`: consumes a purchased rarity egg, rolls its outcome, prevents duplicate species, tracks pity, and enforces the 500-pet collection cap.

## One-time deployment

1. Install Node.js 20 or later and the Firebase CLI.
2. In PowerShell, run:
   ```powershell
   npm install -g firebase-tools
   firebase login
   firebase use gen-lang-client-0944915133
   ```
3. From the repository root:
   ```powershell
   cd functions
   npm install
   cd ..
   firebase deploy --only functions --project gen-lang-client-0944915133
   ```
4. Publish the updated Firestore rules as well:
   ```powershell
   firebase deploy --only firestore --project gen-lang-client-0944915133
   ```

Cloud Functions deployment requires the Firebase project to have billing enabled on the Blaze plan. Review the estimated usage and billing alerts in Firebase Console before deploying. Do not put service-account keys, private keys, or Firebase tokens in the repository.

The GitHub Android build validates the function JavaScript syntax and the Firestore rules tests; it does not deploy functions or publish production rules.
