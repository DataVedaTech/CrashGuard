# Clean UI, Top-Left Corner Settings Menu & Mandatory Setup Popup Rule

Follow these mandatory UI/UX architecture rules across this project:

1. **Zero Settings on the Main UI Screen**:
   - The main Home screen must contain **only core operational actions and live status** (Driving Crash Protection, Women's 3-Tap Pocket Shield, and 1-Tap Emergency SOS / Helpline buttons).
   - Never place settings cards, sensitivity selectors, or configuration navigation cards on the main Home screen body.
2. **Consolidate All Settings in the Top-Left Corner Menu (`☰`)**:
   - All settings, Emergency Contacts configuration, Medical & Insurance Profile, Trip & Incident History, Sensor & Alert Diagnostics, Sensitivity settings, and Privacy preferences must reside inside the **Top-Left Corner Menu (`☰` ModalNavigationDrawer)**.
3. **Mandatory Emergency & Insurance Setup Popup on Every Application Entry**:
   - Every time the user opens/enters the application, display a **Mandatory Emergency & Insurance Setup Popup Dialog** prompting the user to enter or confirm their **Preferred Language** (English / Hindi / Marathi), Full Name, Blood Group, Motor/Health Insurance Details (**optional**: many users don't have the policy number handy), Medical Allergies/Conditions (optional), and Primary Emergency Contact.
4. **Language is chosen only in that startup popup**:
   - Do not add a language switcher anywhere else (no settings screen, no drawer badge).
