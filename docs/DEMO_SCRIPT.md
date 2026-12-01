# 2-minute demo: script

The rubric is strict about two minutes, so aim for **1:50 to 1:55**. Record at 1280x800 or full-screen 1080p, screen only, voice-over optional. Rehearse twice, then record once. Speed up nothing except long waits.

## Before recording
- Fresh demo data: `DROP DATABASE pos_db;` in MySQL, start the app once to recreate it, close it.
- Close other windows and notifications. Increase system font scaling only if the video is hard to read.
- Have these logins ready (all in the README): `admin`, `manager_lhr`, `operator_lhr`, `cashier_lhr`.
- Decide a new branch name to type: `LHR02`, "Lahore Gulberg", "Lahore".

## Timeline

| Time | What you show | What you say (one short sentence) |
|---|---|---|
| 0:00 - 0:10 | Splash → role selection → click **Super Admin** → login `admin` | "Four roles, one login screen. Starting as Super Admin." |
| 0:10 - 0:25 | Dashboard stats → **Manage Branches** → create `LHR02` | "The Super Admin creates a new branch with a unique code." |
| 0:25 - 0:40 | Back → **Branch Managers** → create a manager for `LHR02` | "And assigns a manager to it. One manager per branch is enforced." |
| 0:40 - 0:50 | Logout → **Branch Manager** `manager_lhr` → **Staff** → add a Cashier | "A manager only sees and manages their own branch." |
| 0:50 - 1:10 | Logout → **Data Entry Operator** `operator_lhr` → **Products** → add a product with opening stock → **Branch stock** tab, restock 20 | "The operator maintains the catalogue and stock. Every change is logged." |
| 1:10 - 1:40 | Logout → **Cashier** `cashier_lhr` → click 3 to 4 products, set discount 10, **Checkout** → receipt appears → note stock numbers dropped on the cards | "The cashier sells. Discount, tax, sale, stock deduction and receipt happen in one database transaction." |
| 1:40 - 1:55 | Logout → **Branch Manager** → **Sales & Inventory** → sales chart and low-stock rows → **Save snapshot** | "The manager sees today's sale in the report, and can save a snapshot of it." |

That covers the rubric's "major workflows": branch → manager → staff → product → stock → sale → report, across all four roles.

## If you have 15 spare seconds: offline mode
Do this only if the timeline above ends by 1:40. As operator, stop MySQL (Windows: `net stop MySQL80` in an admin terminal, Linux: `sudo systemctl stop mysql`), add a product. The orange "saved offline" banner shows. Start MySQL again and press **Upload offline data**. If it does not fit in two minutes, keep it for the live Q&A instead.

## Tips
- Type fast but not frantically. Use short usernames; passwords are in the README.
- If something goes wrong in a take, stop and redo it. Do not try to fix it in the middle.
- Export as MP4, upload to Google Drive or YouTube (unlisted), and paste the link in `README.md` under **Demo**.
