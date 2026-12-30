# Bibliotica feature and account configuration review

## Account identities
- GOD bootstrap email: hariprasath0615@gmail.com (verified Google email required).
- LIBRARIAN bootstrap email: zebraa0627@gmail.com (verified Google email required).
- The librarian identity is restricted to LIBRARIAN permissions; it does not receive God-only gift, audit, or global-control privileges.
- Firestore rules and client bootstrap logic include the librarian email. Deploy the updated Firestore rules before testing this login.

## Feature inventory from source review
- Academy World dashboard: present.
- Grand Library: present (catalogue and borrowing flows in source).
- Pet Sanctuary and Creature Album: present.
- Pet Arena: present (challenge, accept/decline, attack flow in source).
- Dungeon World: present (create/join rooms, boss combat, rewards in source; true four-player live synchronized play needs runtime/backend verification).
- House Hall: present with all-time, weekly, monthly house standings and top scholar ranking.
- Calendar Observatory: present with month navigation, selected-day events, and issued-book due dates.
- Enchanted Message Tower: present with inbox, category filtering, search, archive view, announcements and gift reveal/claim UI.
- Secret God Realm: present and conditionally shown for server-verified God sessions.
- Daily login streak: present; streak logic updated to increment on consecutive days and reset to day 1 after a missed day.
- Notes/Diary: not found in the reviewed source. This feature has not been implemented.
- Library waitlist, reading sessions, and reading statistics: model/repository/source paths exist in parts; end-to-end runtime verification remains outstanding.

## Test status
This was a static source review. No successful Gradle build, Firestore emulator run, signed-in Firebase test, or physical-device test was available in this environment. Therefore all listed features are marked source-present, not runtime-passed. The new email bootstrap must be tested with both Google accounts after deploying rules and registering the OAuth signing fingerprints.
