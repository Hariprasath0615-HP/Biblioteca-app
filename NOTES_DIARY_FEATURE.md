# Scholar's Journal — Notes & To-do List

## Included
- New **Notes & Tasks** destination in the existing academy navigation drawer.
- Private notes/diary entries and to-do items for every authenticated role.
- Create, edit and delete entries.
- Mark tasks complete/incomplete.
- Pin important entries.
- Filter between Everything, Notes/Diary and To-do.
- Live Firestore synchronization scoped to the signed-in user's UID.
- Firestore rules reject cross-user reads/writes, forged ownership and unexpected fields.
- Added Firestore emulator regression tests for privacy and field validation.

## Firebase deployment
Deploy the updated `firestore.rules` to the same named Firestore database used by the app before testing this feature. Existing entries are stored in `personal_notes` and are private to their owner.

## Verification limitation
Static source-wiring checks passed. Android compilation and Firestore emulator tests were not run because the Gradle distribution and required dependencies could not be downloaded in this environment. Run the GitHub Actions build and Firestore emulator tests before release.
