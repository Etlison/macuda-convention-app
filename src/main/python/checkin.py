#!/usr/bin/env python3
"""
Secure Route Guidance System
- Menu driven
- Looping execution
- Point1 clearance validation
- Code Red alerting
- Logging with timestamps
"""

import logging
from datetime import datetime

# ---------------- Logging ----------------
logging.basicConfig(
    filename="route_system.log",
    level=logging.INFO,
    format="%(asctime)s | %(levelname)s | %(message)s",
)

# ---------------- Helpers ----------------
def timestamp():
    return datetime.now().strftime("%Y-%m-%d %H:%M:%S")


def appreciation():
    msg = "Thank you Etien and the entire Gateway-Tech staff for providing clear directions."
    print(f"\n{msg}\n")
    logging.info(msg)


def code_red(reason):
    alert = (
        "CODE RED ACTIVATED | Danger looms in delay | "
        "FBI Headquarters alerted on HIGH GEAR — CODE 0101"
    )
    print("\a\a\a")  # terminal alarm
    print(f"\n🚨 {alert} 🚨")
    print(f"Reason: {reason}\n")
    logging.error(f"{alert} | Reason: {reason}")


def show_menu():
    print("========== ROUTE MENU ==========")
    print("1. Sarjapur")
    print("2. Marathalli")
    print("3. Airport")
    print("4. Point1 (High Security)")
    print("5. Exit")
    print("================================")


def point1_clearance():
    print("\n🔒 HIGH SECURITY ZONE 🔒")
    print("Please remain still. Security activated.")
    print("Secret Service validating identity...\n")
    logging.warning("Point1 accessed")

    while True:
        code = input(
            "Enter White House clearance code (1002k / 2002k): "
        ).strip().casefold()

        if code == "1002k":
            print("\n✅ LOW PROFILE CLEARANCE GRANTED\n")
            logging.info("Point1 clearance: LOW PROFILE")
            break

        elif code == "2002k":
            print("\n✅ HIGH PROFILE CLEARANCE GRANTED\n")
            logging.info("Point1 clearance: HIGH PROFILE")
            break

        else:
            code_red("Invalid White House clearance code")
            break


# ---------------- Main Loop ----------------
def main():
    logging.info("Secure Check-in System started")

    while True:
        show_menu()
        choice = input("Select option (number or name): ").strip().casefold()

        if choice in ("1", "sarjapur"):
            print("\nPlease take the Green Line metro.")
            appreciation()

        elif choice in ("2", "marathalli"):
            print("\nPlease take the Yellow Line metro.")
            appreciation()

        elif choice in ("3", "airport"):
            print("\nPlease take the Red Line metro.")
            appreciation()

        elif choice in ("4", "point1"):
            point1_clearance()

        elif choice in ("5", "exit", "quit"):
            print("\nExiting system. Stay safe.\n")
            logging.info("System exited")
            break

        else:
            code_red(f"Invalid input: {choice}")

        print(f"[{timestamp()}] System ready for next input.\n")


if __name__ == "__main__":
    main()
