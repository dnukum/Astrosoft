Astrosoft
=========

Astrosoft is a free indian astrology software program for astrologers

## For End-Users (Download & Run):

You do **not** need to download the source code or install Git/Ant to run Astrosoft.

1. **Install Java 21 (LTS):**
   * Download and install Java (JRE or JDK 21 LTS) from [Adoptium Temurin](https://adoptium.net/) or [Oracle](https://www.oracle.com/java/technologies/downloads/).
   * Run `java -version` to verify Java 21 is installed.
2. **Download the Release Package:**
   * Go to [GitHub Releases](https://github.com/dnukum/Astrosoft/releases/latest) and download the latest `Astrosoft-<version>.zip` archive.
   * Extract (unzip) the archive and open the extracted `AstroSoft` folder.
3. **Launch Astrosoft:**
   * **On Windows:**
     * Double-click `RunAstroSoft20.bat` (or run it from Command Prompt).
   * **On macOS / Linux:**
     * **macOS Applications & Dock Setup (Recommended on Mac):** Double-click `InstallMacApp.command` in Finder (or run `./InstallMacApp.command`) to install `Astrosoft20.app` into `/Applications`, then drag it to your Dock. Log files are placed at `~/Library/Logs/Astrosoft20/astrosoft.log`.
     * **Launch via Terminal:**
       Ensure the launch scripts are executable:
       ```bash
       chmod +x RunAstroSoft20.sh bin/RunAstroSoft20.sh InstallMacApp.command
       ```
       Launch Astrosoft:
       ```bash
       ./RunAstroSoft20.sh
       ```
       *(Or from `bin`: `cd bin && ./RunAstroSoft20.sh`)*

> **Note:** The launch scripts include `--add-exports` and `--add-opens` flags configured for Java 21 to access Swing/AWT desktop components cleanly.

Features:
---------

+ Birth Chart:   Provides Birth chart of individual with details of Lagna, Rasi, Nakshata, Thithi, Paksha, Siderial Time, Dasa Balance. 

+ Planetary Positions:   Provides Longitudes, Rasi, Nakshathra Pada postion of all planets and jaimini karakas. 

+ Bhava Positions:   Provides Start , Mid and End Positions for all bhavas. 

+ Divisional charts:  Computes Bhava, Navamsa and all 16 shodasha varga charts. 

+ Vimshottari dasa:  Computes Vimshottari dasa details up to anthra. 

+ Interactive Dasa Timeline & Transit Comparison: Visualizes Vimshottari Dasa timelines and lets you step through Gochara / Transit charts directly from Horoscope and Panchang views.

+ Ashtavarga:  Computes Ashtavarga of all planets with trikona, ekathipathya reduction and gunaharas. 

+ Shadbala:  Computes all shadbala of planets with ishta bala, kashta bala, bhava bala and ranks them based on strength. 

+ Ephemeris:  Provides daily and monthy Ephemeris for all the planets. 

+ Panchang:  Provides daily panchang with details of Nakshathra, Thithi, Yoga, Sunrise/Sunset, Rahu kala, Yama kanda, Auspicious time. 

+ My Muhurta & Balam Calendar: Provides personal Muhurta evaluation with dual-profile Tara/Chandra Balam calendars, exact Thithi transition timestamps, and Subha Hora snapping.

+ Marriage Match:  Unified single-screen Marriage Match dashboard providing Kuta compatibility, Papa Samya dosha evaluation, dual divisional charts (Rasi / Navamsa), and dual Shadbala bar chart comparison.

+ Chart Notes & Persistent Documents: Built-in chart notes pane saved alongside Horoscope (`.ash`), Muhurta (`.asm`), and Marriage Match (`.asc`) files. 

+ Ayanamsa:  Supports Lahari, Raman and Krishnamoorthy ayanamsa. 

+ Rahu Node Calculation:  Supports both Mean Node and True Node options for Rahu/Ketu. 

+ Location:  All calculations can be computed for any place in world by providing latitude / longitude. It also has built-in latitudes / longitudes for all cities in India. 

+ Language:  Available in English and Tamil. 

For Developers (Build from Source):
----------------------------------

1. Install JDK (Java 21 LTS), [Apache Ant](https://ant.apache.org/bindownload.cgi), and Git, and ensure they are on your system `PATH`.
2. Clone the repository and navigate to the project directory:
   ```bash
   git clone https://github.com/dnukum/Astrosoft.git
   cd Astrosoft
   ```
3. Compile the source code:
   ```bash
   ant compile
   ```
4. Run the unit and regression test suite:
   ```bash
   ant test
   ```
5. Build and package the application:
   ```bash
   ant deploy
   ```
6. Build, deploy, and launch the application:
   ```bash
   ant deploy-run
   ```
7. Create the standalone end-user distribution zip (`release/Astrosoft.zip`):
   ```bash
   ant dist
   ```

License:
---------
Astrosoft source code is licensed under [GNU General Public License version 2](http://www.gnu.org/licenses/old-licenses/gpl-2.0.html)
