#!/usr/bin/env bash
# Creates labels, the milestone, the project board and all Phase 1 issues on GitHub.
#
# Before running:
#   1. Install GitHub CLI: https://cli.github.com
#   2. gh auth login
#   3. gh auth refresh -s project          (needed to create the project board)
#   4. Run this from inside your cloned repo:  bash scripts/setup-github.sh
#
# Run it ONCE (running it twice creates duplicate issues).
# Assign each issue to a team member afterwards (on the board or with: gh issue edit <n> --add-assignee <user>).

set -e

OWNER="${PROJECT_OWNER:-@me}"        # set PROJECT_OWNER=your-org if the repo belongs to an organization
MILESTONE="Phase 1 - Demo"
DUE="2026-11-27T23:59:00Z"

echo "Creating labels..."
for l in backend frontend devops bug enhancement docs testing; do
  gh label create "$l" --force >/dev/null
done

echo "Creating milestone..."
gh api repos/{owner}/{repo}/milestones -f title="$MILESTONE" -f due_on="$DUE" >/dev/null 2>&1 || echo "  (milestone already exists, continuing)"

echo "Creating project board..."
PROJECT_NUMBER=$(gh project create --owner "$OWNER" --title "Library System - Phase 1" --format json --jq .number)
gh project link "$PROJECT_NUMBER" --owner "$OWNER" >/dev/null 2>&1 || true
echo "  Project number: $PROJECT_NUMBER"

issue() {  # issue "title" "labels" "body"
  url=$(gh issue create --title "$1" --label "$2" --milestone "$MILESTONE" --body "$3")
  gh project item-add "$PROJECT_NUMBER" --owner "$OWNER" --url "$url" >/dev/null
  echo "  $url"
}

echo "Creating issues..."

# ---- Member 1: Team Lead / Setup ----
issue "Set up GitHub Project board and milestones" "devops,docs" \
"Create the board columns Todo / In Progress / Done, add fields Priority, Estimate and Due date, and assign every issue.

**Done when:** every team member can see their tasks on the board.
**Priority:** High | **Estimate:** 1h | **Due:** 26 Nov"

issue "Protect the main branch" "devops" \
"Settings > Branches: require a Pull Request and 1 review before merging into main, and require the Build and Test action to pass.

**Done when:** pushing directly to main is blocked.
**Priority:** High | **Estimate:** 0.5h | **Due:** 26 Nov"

issue "Verify the GitHub Actions workflow runs green" "devops,testing" \
"Check .github/workflows/build.yml runs on push and on Pull Requests (compile, run tests, smoke test the API). Explain in the README what it automates.

**Done when:** the Actions tab shows a green run.
**Priority:** High | **Estimate:** 1h | **Due:** 26 Nov"

issue "Final demo rehearsal and README update" "docs" \
"Run the full demo with the whole team: add a book, add a member, lend, return, close the program, reopen it and check the data is still there. Add screenshots and a who-did-what section to the README.

**Priority:** Medium | **Estimate:** 1.5h | **Due:** 27 Nov"

# ---- Member 2: Backend Books ----
issue "Prevent duplicate books" "backend,enhancement" \
"The same title and author can be added twice. In LibraryService.addBook reject a book when the same title and author already exist (case-insensitive) with a clear error message.

**Done when:** adding a duplicate shows an error in the UI.
**Priority:** Medium | **Estimate:** 1.5h | **Due:** 27 Nov"

issue "Sort books by title, author or year" "backend,enhancement" \
"Add an optional sort query parameter to GET /api/books (title, author, year).

**Done when:** GET /api/books?sort=year returns books ordered by year.
**Priority:** Low | **Estimate:** 1.5h | **Due:** 27 Nov"

issue "Add more unit tests for book rules" "backend,testing" \
"Extend backend/src/tests/ServiceTests.java with tests for updating a book, searching with no results, and any new rule you add (duplicates, sorting).

**Done when:** tests pass locally and in GitHub Actions.
**Priority:** High | **Estimate:** 2h | **Due:** 27 Nov"

# ---- Member 3: Backend Members + Loans ----
issue "Show a member's loan history" "backend,enhancement" \
"Add GET /api/members/{id}/loans returning all loans (active and returned) of one member.

**Done when:** the endpoint returns the right loans and a 404 for an unknown member.
**Priority:** Medium | **Estimate:** 2h | **Due:** 27 Nov"

issue "Keep loan history readable after deleting a book or member" "backend,bug" \
"When a book or member is deleted, old loans show (deleted book) / (deleted member). Fix it, for example by storing the title and name inside the loan row when the loan is created. Existing data files must still load.

**Done when:** old loans still show the real title and name after deletion.
**Priority:** Medium | **Estimate:** 1.5h | **Due:** 27 Nov"

issue "Add more unit tests for member and loan rules" "backend,testing" \
"Extend backend/src/tests/ServiceTests.java: deleting a member who has a borrowed book, updating a member with an invalid email, and the loan-history endpoint.

**Done when:** tests pass locally and in GitHub Actions.
**Priority:** High | **Estimate:** 2h | **Due:** 27 Nov"

# ---- Member 4: Frontend Books + Dashboard ----
issue "Add a category filter to the Books page" "frontend,enhancement" \
"Add a dropdown next to the search box to show only one category.

**Done when:** choosing a category filters the table and works together with the search box.
**Priority:** Medium | **Estimate:** 2h | **Due:** 27 Nov"

issue "Show overdue books clearly on the Dashboard" "frontend,enhancement" \
"Highlight overdue rows in the Books waiting to come back table and show how many days late each one is.

**Done when:** an overdue loan looks different from a normal one.
**Priority:** Medium | **Estimate:** 1.5h | **Due:** 27 Nov"

issue "Show a friendly message when the server is not running" "frontend,bug" \
"Check what each page shows when the backend is stopped and improve it, with a Try again button.

**Done when:** stopping the backend and refreshing shows a clear message instead of a blank page.
**Priority:** Low | **Estimate:** 1h | **Due:** 27 Nov"

# ---- Member 5: Frontend Members + Loans + CSS ----
issue "Add search to the Members page" "frontend,enhancement" \
"Add a search box that filters members by name or email.

**Done when:** typing filters the list live.
**Priority:** Medium | **Estimate:** 2h | **Due:** 27 Nov"

issue "Show late days and kept time on the Loans page" "frontend,enhancement" \
"For overdue loans show X days late. For returned loans show how long the book was kept.

**Done when:** both are visible in the table.
**Priority:** Medium | **Estimate:** 1.5h | **Due:** 27 Nov"

issue "Polish the layout on phones and small screens" "frontend,enhancement" \
"Test every page at phone width. Fix overflowing tables, small buttons and the modal on small screens.

**Done when:** all four pages are usable at 375px wide.
**Priority:** Low | **Estimate:** 2h | **Due:** 27 Nov"

echo
echo "Done. Open the Projects tab of your repo to see the board."
echo "Next: assign each issue to a team member."
