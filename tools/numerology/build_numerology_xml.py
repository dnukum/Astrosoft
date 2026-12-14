#!/usr/bin/env python3
"""
Offline extraction, Vedic translation validation, and XML/audit generator for
Pandit Sethuraman's Athirsta Vignanam (Kovai Sakthi edition).

Generates:
  1. resources/NumerologyReadings.xml
  2. spec/designs/numerology_translation_audit.md
"""

import argparse
import os
import subprocess
import sys
import xml.sax.saxutils as saxutils

# Locked Vedic/Jyotish and 1954 classical Tamil glossary
VEDIC_GLOSSARY = {
    "சகடயோகம்": "Sakata Yoga (cyclical wheel-like ups and downs of fortune)",
    "மூலாதாரம்": "Muladhara chakra",
    "ஸகஸ்ராரம்": "Sahasrara chakra",
    "வாக்கு": "Vāk (speech / eloquence / power of the spoken word)",
    "வாக்கு பலிதம்": "Vāk-palitam (prophetic or unfailing speech)",
    "த்ரிலோகவஸ்யம்": "Trilokavasyam (magnetic attraction over the three worlds)",
    "ஜனவஸ்யம்": "Janavasyam (effortless rapport, public following, and persuasive influence over crowds)",
    "ராஜ வஸ்யம்": "Raja Vasyam (commanding the favor of rulers and high authorities)",
    "மோகினி வித்தை": "Mohini Siddhi (mesmeric charm and power of attraction)",
    "காரிய சித்தி": "Karya Siddhi (unfailing accomplishment of undertakings)",
    "லக்ஷ்மி கடாக்ஷம்": "Lakshmi Kataksham (divine grace of wealth and prosperity)",
    "ஜல ஸ்தம்பம்": "Jala Stambham (yogic mastery over water/elements)",
    "கேசரி": "Khechari Siddhi (higher yogic mastery of breath and ether)",
    "தீவிரவாதி": "ardent, uncompromising person of intense conviction (NOT 'terrorist')",
}

PLANET_MAP = {
    1: "Sun",
    2: "Moon",
    3: "Jupiter",
    4: "Rahu",
    5: "Mercury",
    6: "Venus",
    7: "Ketu",
    8: "Saturn",
    9: "Mars",
}

RULERS = {
    1: {
        "planet": "Sun",
        "en": (
            "Governed by Surya (Sun). Signifies royal patronage, natural leadership, "
            "unwavering willpower, administrative command, and truthfulness. When aligned "
            "with birth or destiny numbers 1, 4, or 8, a Number 1 name bestows steady "
            "elevation, dignity, and lasting renown."
        ),
        "ta": (
            "சூரிய ஆதிக்கம். அரசாங்க ஆதரவு, தலைமைப் பண்பு, நேர்மை, தன்னம்பிக்கை, "
            "நிர்வாகத் திறமை மற்றும் சுய கௌரவத்தைக் குறிக்கும். பிறந்த தேதியோ கூட்டு "
            "எண்ணோ 1, 4, 8 ஆக இருந்தால் 1 எண் வரும் பெயர் பூரண பலனைத் தரும்."
        ),
    },
    2: {
        "planet": "Moon",
        "en": (
            "Governed by Chandra (Moon). Signifies fertile imagination, artistic "
            "sensitivity, mental speed, and gentle empathy. Because the Moon waxes and "
            "wanes, a standalone 2 vibration can bring self-doubt or fluctuating resolve "
            "unless anchored by a strong compound number."
        ),
        "ta": (
            "சந்திர ஆதிக்கம். கற்பனா சக்தி, கலை ஆர்வம், சாந்த குணம் மற்றும் மனோவேகம் "
            "ஆகியவற்றைத் தரும். வளர்தலும் தேய்தலும் உடைய சந்திர ஆதிக்கத்தால் பெயர் "
            "எண்ணை அதிர்ஷ்டகரமாக அமைத்துக் கொள்வது அவசியம்."
        ),
    },
    3: {
        "planet": "Jupiter",
        "en": (
            "Governed by Guru (Jupiter). Signifies dharma, tireless industry, higher "
            "learning, wise counsel, respect for elders and tradition, and selfless "
            "service that elevates the native to positions of high trust and honor. "
            "A Name Number totaling 3 is best adopted when the Birth or Destiny number "
            "is 3; otherwise the native may toil ceaselessly while others enjoy the fruits."
        ),
        "ta": (
            "குரு ஆதிக்கம். ஊக்கம், உழைப்பு, தியாக சிந்தை, நேர்மை, பெரியோரை மதித்தல் "
            "மற்றும் கல்வி கேள்விகளில் தேர்ச்சியைக் குறிக்கும். மற்ற கிரகங்களின் "
            "அமைப்பைத் தன் நன்மையால் சீர்திருத்தும் சுப கிரகம். பிறந்த எண் 3 உடையவர்களுக்கே "
            "பெயர் எண் 3 சிறந்தது; மற்றவர்களுக்குத் தன் உழைப்பின் பலனைப் பிறர் அனுபவிக்கும் நிலை ஏற்படலாம்."
        ),
    },
    4: {
        "planet": "Rahu",
        "en": (
            "Governed by Rahu. Signifies sudden, unexpected transformations, bold social "
            "and intellectual reform, unconventional thinking, and the resilience to "
            "overcome opposition and sudden reversals."
        ),
        "ta": (
            "இராகு ஆதிக்கம். எதிர்பாராத மாறுதல்கள், நூதன சீர்திருத்தக் கருத்துக்கள், "
            "துணிச்சல் மற்றும் எதிர்ப்புகளைக் கடந்து முன்னேறும் ஆற்றலைக் குறிக்கும்."
        ),
    },
    5: {
        "planet": "Mercury",
        "en": (
            "Governed by Budha (Mercury). Signifies commercial acumen, intellectual "
            "versatility, quick wit, resourcefulness, and Janavasyam (effortless rapport, "
            "public following, and persuasive influence over crowds) that harmonizes "
            "with people born under all numbers."
        ),
        "ta": (
            "புதன் ஆதிக்கம். சமயோசித புத்தி, வியாபார சாமர்த்தியம், சுறுசுறுப்பு மற்றும் "
            "எல்லா எண்களில் பிறந்தவர்களையும் கவர்ந்து சேர்த்துப் பிடித்துக் கொள்ளும் "
            "ஜனவஸ்ய சக்தி வாய்ந்தது."
        ),
    },
    6: {
        "planet": "Venus",
        "en": (
            "Governed by Sukra (Venus). Signifies artistic refinement, charm, eloquence "
            "(Vāk), material comfort, domestic harmony, and magnetic attraction that "
            "draws wealth, patronage, and luxury."
        ),
        "ta": (
            "சுக்ரன் ஆதிக்கம். கலை ஆர்வம், முக வசீகரம், வாக்கு சாதுர்யம், சுகபோக "
            "வாழ்க்கை மற்றும் செல்வ வளத்தைக் குறிக்கும்."
        ),
    },
    7: {
        "planet": "Ketu",
        "en": (
            "Governed by Ketu. Signifies spiritual depth, philosophical inquiry, "
            "intuition, detachment from convention, and sudden insights. Bestows "
            "distinction in research, contemplation, and higher wisdom."
        ),
        "ta": (
            "கேது ஆதிக்கம். ஆன்மீக நாட்டம், தத்துவ ஆராய்ச்சி, உள்ளுணர்வு மற்றும் "
            "உயர்ந்த லட்சியங்களைக் குறிக்கும்."
        ),
    },
    8: {
        "planet": "Saturn",
        "en": (
            "Governed by Sani (Saturn). Signifies intense perseverance, karmic trials, "
            "deep endurance, and monumental achievement forged through severe struggle. "
            "An 8 name total never yields an ordinary, quiet life—bringing either harsh "
            "trials or heavy, burdened authority—so the author advises avoiding or changing "
            "8-total personal, house, or business names."
        ),
        "ta": (
            "சனி ஆதிக்கம். கடுமையான உழைப்பு, சோதனைகளைக் கடந்து பெறும் வெற்றி மற்றும் "
            "வைராக்கியத்தைக் குறிக்கும். பெயர் எண் 8 சாதாரண அமைதியான வாழ்வைத் தராது; "
            "கடும் போராட்டத்தையோ சுமையான அதிகாரப் பொறுப்பையோ தருவதால் பெயர், வீடு, "
            "வியாபார எண்களில் 8-ஐத் தவிர்ப்பது நலம்."
        ),
    },
    9: {
        "planet": "Mars",
        "en": (
            "Governed by Sevvai (Mars). Signifies indomitable courage, pioneering energy, "
            "commanding authority, and fearless determination that triumphs over fierce "
            "obstacles and competition. As a Name Number, 9 often performs even better "
            "than Birth Number 9, infusing vigor and resourcefulness into natives of other numbers."
        ),
        "ta": (
            "செவ்வாய் ஆதிக்கம். வீரம், துணிச்சல், தளராத ஊக்கம், அதிகாரப் பதவி மற்றும் "
            "எதிர்ப்புகளைத் தகர்த்து வெற்றி பெறும் ஆற்றலைக் குறிக்கும். பிறந்த எண் 9-ஐ விடப் "
            "பெயர் எண் 9 மற்ற எண்களில் பிறந்தவர்களுக்கும் ஊக்கத்தையும் சாமர்த்தியத்தையும் தந்து நன்மை செய்யும்."
        ),
    },
}

# All 106 Compound Numbers (3..108) from Athirsta Vignanam (Chapters 1..9 எழுத்து sections)
# Format: number: (verdict, summary_en, summary_ta, audit_note)
COMPOUNDS = {
    # --- CHAPTER 1: SUN (Root 1) — Compounds 10, 19, 28, 37, 46, 55, 64, 73, 82, 91, 100 ---
    10: (
        "MIXED",
        "Symbolizes the ascent of Kundalini from Muladhara to Sahasrara and its return (the ancient serpent-and-wheel emblem). Bestows honour, dignity, self-confidence, and public renown without financial scarcity, yet the joining of zero with one creates Sakata Yoga—cyclical ups and downs of fortune like a revolving wheel.",
        "இது யோகத்தில் மூலாதாரத்திலிருந்து ஸகஸ்ராரம் வரை குண்டலினி செல்வதையும் பின்னர் திரும்பி மூலாதாரத்திற்கே வருவதையும் குறிக்கும் சப்தம் ஆகும். பெயரில் இவ்வெண் உடையவர் கண்ணியமும் கீர்த்தியும் தன்னம்பிக்கையும் உடையவராவார்; பணத்தட்டுப்பாடு இராது. ஆயினும் ஒன்று பூஜ்யத்துடன் சேர்வதால் 'சகடயோகம்' ஏற்பட்டு சக்கரம் சுழல்வது போல் வாழ்வில் ஏற்றத்தாழ்வுகள் மாறி மாறி வரும்.",
        "Fixed OCR 'ய ோகத்தில்' and mistranslated 'Sakata Yoga' (cyclical wheel of fortune).",
    ),
    19: (
        "AUSPICIOUS",
        "Celebrated in Sanskrit texts as 'Trilokavasyam' (attraction over the three worlds) and in ancient Egyptian lore as the 'Prince of Heaven'. Like the rising Sun that knows no setting, this number brings ever-increasing status, honour, joy, wealth, a devoted spouse, and youthful vitality into old age.",
        "'த்ரிலோகவஸ்யம்' என்று சமஸ்கிருத நூல்களும், 'தேவலோகத்தின் அரச குமாரன்' என்று எகிப்திய நூல்களும் வர்ணிக்கும் இவ்வெண் உதய சூரியனைக் குறிப்பதால், பொழுது ஏற ஏற அதிகப்படும் சூரிய ஒளி போல வாழ்க்கை மேன்மை அடைந்து கொண்டே போகும். பதவி, கௌரவம், சந்தோஷம், வெற்றி, செல்வம், நல்ல வாழ்க்கைத் துணை மற்றும் முதுமையிலும் இளமைத் துடிப்பு ஆகியவற்றை அளிக்கும்.",
        "Restored 'Trilokavasyam' and rising-Sun analogy.",
    ),
    28: (
        "INAUSPICIOUS",
        "Grants progress and comfort at the beginning of life, but carries a contradictory vibration of reversal. Provokes rivalry in every undertaking, forces one to restart life anew, and causes hard-earned wealth to be lost unexpectedly through friends, relatives, or litigation. Must be regarded as an unfortunate compound number.",
        "வாழ்க்கையின் ஆரம்பத்தில் முன்னேற்றத்தையும் சுகத்தையும் தரும் இவ்வெண் நேர்மாறான தன்மைகளை உடையது. எக்காரியத்தில் ஈடுபடினும் போட்டியையும் சிரமங்களையும் உண்டாக்கி வாழ்க்கையைத் திரும்பத் தொடங்க நேரும். நண்பர்களாலும் உறவினர்களாலும் எதிர்பாராத நஷ்டங்கள் ஏற்பட்டு கஷ்டப்பட்டு சேமித்த பொருளை இழக்க நேரும்; இது துரதிர்ஷ்டகரமான எண்ணாகும்.",
        "Fixed absurd MT error where 'எக்காரியத்தில் ஈடுபடினும்' was translated as 'monogamy'.",
    ),
    37: (
        "AUSPICIOUS",
        "A supremely fortunate number that rapidly elevates even a person of modest beginnings to an exalted station. Bestows magnetic charm, triumph in love, devoted friends and benefactors of high status, fortunate business partners bringing capital, artistic taste, eloquence (Vāk-chaturyam), and unexpected victories. Avoid greed once elevated.",
        "இவ்வெண் மிக்க அதிர்ஷ்டகரமானதாகும். சாதாரண நிலையில் உள்ளவரையும் மகோன்னதமான நிலைக்கு வேகமாக உயர்த்தும். மிகுந்த வசீகரமும், காதலில் வெற்றியும், உயர்ந்த நண்பர்கள் மற்றும் கூட்டாளிகளின் ஆதரவும், கலை ஆர்வமும், வாக்கு சாதுர்யமும், எதிர்பாராத வெற்றிகளும் உண்டாகும். உன்னத நிலையடைந்த பின் பேராசையைத் தவிர்ப்பது அவசியம்.",
        "Fixed OCR 'ெோமோன் ர்' -> 'சாமான்யர்' and restored Vāk-chaturyam.",
    ),
    46: (
        "AUSPICIOUS",
        "Described in ancient texts as the 'forehead beneath a crowned head'—signifying that wisdom, intellect, and discrimination earn the crown. Helps one reach the pinnacle of any profession, elevates even those of humble birth to ruling authority, and brings steadily increasing wealth and status with age when paired with upright conduct.",
        "இது கிரீடம் அணிந்த தலையின் கீழ் உள்ள நெற்றி என்று பூர்வ நூல்களில் வர்ணிக்கப்பட்டுள்ளது. விவேகம், புத்திசாலித்தனம், அறிவு இவைகளைச் சரியாகப் பயன்படுத்தினால் கிரீடம் கிடைக்கும் என்பதே இதன் பொருள். எத்தொழில் புரியினும் அதன் சிகரத்தை அடைய உதவும்; சாதாரண குடும்பத்தில் பிறந்தவரையும் அரசாளும் பதவிக்கு உயர்த்தி வயது ஏற ஏற செல்வமும் அந்தஸ்தும் அளிக்கும்.",
        "Verified against book p. 55 & p. 125 (Dr. Rajendra Prasad / Dr. S. Radhakrishnan = 46).",
    ),
    55: (
        "MIXED",
        "Signifies the power of both creation (Srishti) and destruction (Samhara) through a single force, and bestows victory over enemies (Satru Jayam). Confers extraordinary mental strength, lightning-like intellect, and scholarly renown, though if misdirected, excessive intellectual pride can become self-destructive.",
        "இந்த எண் சிருஷ்டி, சம்ஹாரம் இரண்டையும் ஒரே சக்தியால் செய்யக்கூடும் என்பதை உணர்த்துகிறது; சத்ரு ஜெயத்தைத் தருவது. மனோபலத்தையும் சூக்ஷ்ம அறிவையும் மேதாவிலாசத்தையும் தந்து எல்லோரையும் அறிவினால் பிரமிக்கச் செய்து வெற்றி கொள்ளும். சரியான வழியில் உபயோகியாவிட்டால் அதிக மூளை இவர்களையே கெடுத்து விடக்கூடும்.",
        "Preserved Srishti/Samhara and Satru Jayam terminology.",
    ),
    64: (
        "MIXED",
        "Generates friends and enemies in equal measure. Though accompanied by opposition, it bestows extraordinary mental fortitude, skill, high government office, and commanding speech (Vāk) that compels universal respect and accomplishes rare feats.",
        "இந்த எண் நண்பர்களையும் எதிரிகளையும் சம அளவில் உண்டு பண்ணக்கூடியது. வாழ்க்கையில் எதிர்ப்பு இருந்தாலும், மிதமிஞ்சின மனோவலிமையையும் சாமர்த்தியத்தையும் அறிவையும் தந்து செயற்கரிய செயல்களைப் புரியச் செய்து கீர்த்தியையும் அரசாங்கத்தில் பெரும் பதவியையும் வலிமை மிக்க வாக்கையும் உண்டாக்கும்.",
        "Fixed 'வலிமை மிக்க வாக்கு' -> 'commanding speech (Vāk)' instead of 'strong vote'.",
    ),
    73: (
        "AUSPICIOUS",
        "Strengthens mental faculties and brings a steady rise in fame, abundant wealth, and authority. Confers the skill to accomplish objectives quietly, along with government patronage, landed estates, gardens, cattle, and peaceful prosperity when sustained by honesty and devotion.",
        "இவ்வெண் மனோசக்திகளைப் பலப்படுத்திப் படிப்படியாகப் புகழும் செல்வப் பெருக்கும் அதிகாரமும் உயரச் செய்யும். அரசாங்க ஆதரவும், வீடு, தோட்டம், பசுக்கள் மற்றும் போக வஸ்துக்களும் நிறைய உண்டாகும். நேர்மையும் தெய்வ பக்தியும் உடையவரானால் சாந்தியுடன் பிரபுவாக வாழ்வார்.",
        "Clean transcription and translation from book pp. 126-127.",
    ),
    82: (
        "AUSPICIOUS",
        "A remarkably potent number capable of turning an ordinary person into an emperor through tireless industry and duty. Bestows sovereignty over lands rich in gold and gems, supreme fame, magnetic eyes, and yogic powers such as Jala Stambham, though stubbornness and romantic entanglements should be guarded against.",
        "இது மிகவும் சக்தி வாய்ந்த எண்; சாதாரண மனிதனையும் சக்கரவர்த்தியாக்கக் கூடியது. குன்றாத உழைப்பினாலும் கடமையினாலும் இந்திரனைப் போல பூமியில் அரசு செலுத்துபவராகி மகோன்னதமான புகழை அடைவார். கண்களில் காந்த சக்தியும், அப்பியாசித்தால் ஜல ஸ்தம்பம் முதலிய ஸித்திகளும் ஏற்படும்; காதல் விஷயங்களில் வீண் சிக்கல்களைத் தவிர்க்கவும்.",
        "Preserved 'Jala Stambham' (yogic mastery over water).",
    ),
    91: (
        "AUSPICIOUS",
        "Signifies steadfast determination (Vairagyam) and extensive travel. Brings numerous pilgrimages, great wealth through maritime or shipping commerce, mastery in breath-control practices (Pranayama), and a comfortable, prosperous life.",
        "இது வைராக்கியத்தையும் அதிக சஞ்சாரத்தையும் குறிக்கிறது. அநேக யாத்திரைகள் செய்வார்கள். படகு, கப்பல் மூலமாகச் செய்யும் வியாபாரங்களால் பெரும் செல்வம் சேரும். பிராணாயாமம் போன்ற காற்றின் நடையை அனுசரித்த அப்பியாசங்களில் வெற்றியும் சுக வாழ்க்கையும் அமையும்.",
        "Preserved Vairagyam and Pranayama.",
    ),
    100: (
        "MIXED",
        "Grants success in undertakings, abundant wealth, and a long, comfortable life, though it does not create many dramatic opportunities or extraordinary events.",
        "முயற்சிகளில் வெற்றியைத் தரக்கூடிய இவ்வெண் வாழ்க்கையில் அதிக சந்தர்ப்பங்களைச் சரிவர ஏற்படுத்தாது. ஆயினும் பணம் நிறைய இருக்கும்; விசேஷ சம்பவங்களற்ற நீண்ட சுக வாழ்க்கை உண்டாகும்.",
        "Verified against book p. 128.",
    ),

    # --- CHAPTER 2: MOON (Root 2) — Compounds 11, 20, 29, 38, 47, 56, 65, 74, 83, 92, 101 ---
    11: (
        "MIXED",
        "Those with 11 in their name advance in life through unshakeable faith in the Divine and easily attain varied gains. However, sudden, unexpected perils and betrayals by friends or relatives arise as tests of faith: with steadfast faith, elevation is certain; without it, danger follows.",
        "பெயரில் 11-ஐ எண்ணாக உடையோர் தெய்வ நம்பிக்கையால் வாழ்க்கையில் முன்னேறிப் பலவித லாபங்களையும் சுலபமாக அடைவார்கள். நம்பிக்கையைச் சோதிப்பது போல திடீரென எதிர்பாராத ஆபத்துக்களும் நண்பர்கள், உறவினர்களால் ஏமாற்றங்களும் வரும். நம்பினால் உயர்வு நிச்சயம்; நம்பாவிடில் ஆபத்து நிச்சயம்.",
        "Verified against book p. 154.",
    ),
    20: (
        "AUSPICIOUS",
        "A spiritual number symbolizing the clarion call of a drum (Murasoli) that awakens humanity to great deeds. When sounded for peace and selfless service, it relieves worldly suffering, brings mastery in healing (especially toxicology), and draws universal support; if used for selfish ends, it becomes a war-drum leading to downfall.",
        "இது முரசொலியைக் குறிக்கும் ஆத்மீக எண்; தூக்கத்திலிருக்கும் மனித வர்க்கத்தைப் பெரிய காரியங்களுக்குத் தூண்டக்கூடியது. சமாதான முரசானால் உலகினர் துயரங்களை நீக்கி விடுதலையளிக்கும்; விஷ வைத்தியம் பலிதமாகும். தன்னலத்திற்காகச் செயல்படின் தாமதமும் தோல்வியுமே மிஞ்சும்.",
        "Verified against book pp. 154-155.",
    ),
    29: (
        "INAUSPICIOUS",
        "Causes frequent appearances before judges and courts of law, persistent domestic turmoil, treachery from friends and relatives, and severe grief through the opposite sex. Yesterday's admirers become today's detractors, turning married and family life into a constant struggle.",
        "இந்த எண்ணிக்கை உடையவர் அடிக்கடி நீதி ஸ்தலத்தில் நியாயாதிபதி முன்பு நிற்க நேரும். குடும்ப வாழ்க்கையில் பலவிதமான சிக்கல்கள் தோன்றும்; நண்பர்களும் உறவினர்களும் விசுவாசமில்லாதவர்களாகி விடுவர். புருஷர்களானால் ஸ்திரீகளாலும், ஸ்திரீகளானால் புருஷர்களாலும் தீராத கஷ்டத்திற்கு உள்ளாவார்கள்.",
        "Verified against book p. 155 (and p. 56 W.V. PANNATH example where PANNATH = 29).",
    ),
    38: (
        "MIXED",
        "Signifies a gentle, honest nature and patronage from high dignitaries, bringing a gradual rise in fame and wealth even from humble beginnings. Yet it carries the risk of sudden perils, deceitful associates, and an unexpected, shocking end to life.",
        "இந்த எண்ணினால் குறிக்கப்படுவோர் சாந்தமான குணமும் நேர்மையும் உடையவராய் பிரபுக்களின் ஆதரவால் படிப்படியாகப் புகழும் செல்வமும் அதிகரிக்கும். ஆனால் வஞ்சகமான மனிதர்களால் கஷ்டங்களும், எதிர்பாராத ஆபத்துக்களும், வாழ்க்கை முடிவில் திடுக்கிடும் சம்பவமும் நேரும்.",
        "Verified against book p. 155.",
    ),
    47: (
        "MIXED",
        "Produces rapid advancement and financial fortune through single-minded focus on one's goals. However, many bearing this number suffer progressive loss of eyesight that resists medical treatment; abstaining from harming living creatures and avoiding meat is strongly advised.",
        "மிக வேகமாக வாழ்க்கையில் முன்னேறுவோர்களை இந்த எண்ணின் ஆதிக்கத்தில் காணலாம்; பணம் சம்பந்தப்பட்ட வரையில் அதிர்ஷ்டசாலிகள். ஆயினும் இந்த எண்ணிக்கை உள்ள அநேகர் கண்பார்வையை இழந்து சிகிச்சைகள் பலனளிக்காமல் அவதியுறுகின்றனர்; பிற ஜீவன்களைக் கொல்லாமலும் மாமிச ஆகாரங்கள் புசியாமலும் இருப்பது நலம்.",
        "Verified against book pp. 155-156.",
    ),
    56: (
        "INAUSPICIOUS",
        "Full of marvel and illusion (Mayajala): while it can confer fame, Lakshmi Kataksham, and the power to break bonds and locks, its fortune and distinction vanish like a mirage, making it a perilous vibration for worldly stability.",
        "இது அற்புதம் நிறைந்தது; புகழையும் லக்ஷ்மி கடாக்ஷத்தையும் பந்தங்களிலிருந்து விடுவிக்கும் ஜால சக்தியையும் அளிப்பதாகக் கூறினாலும், மனத்திற்கு மாயாஜால சக்தியைத் தந்து மாயம் போல் செல்வமும் சிறப்பும் மறைந்து போகும் ஆபத்தான எண்ணாகும்.",
        "Preserved Lakshmi Kataksham and Mayajala context.",
    ),
    65: (
        "MIXED",
        "Signifies divine grace, spiritual advancement, the full backing of influential patrons, and a happy marriage, though it also carries a susceptibility to sudden hazards and cut or weapon wounds.",
        "இது தெய்வாம்சத்தையும் ஆத்மீக வாழ்வின் முன்னேற்றத்தையும் குறிக்கிறது. செல்வாக்குள்ளவர்களின் ஒத்தாசையும் பூரண ஆதரவும் சந்தோஷகரமான திருமணமும் உண்டு; ஆயினும் சில ஆபத்துக்களும் வெட்டுக் காயங்களும் ஏற்படும்.",
        "Verified against book p. 156.",
    ),
    74: (
        "INAUSPICIOUS",
        "Inspires intense religious devotion and reformist zeal, and aids inner spiritual life, but brings persistent financial stringency and continual sorrow in worldly affairs; not a desirable name number for material prosperity.",
        "இவர்களுக்குத் தீவிர மதப்பற்றும் சீர்திருத்த நோக்கங்களும் இருக்கும்; ஆத்மார்த்த வாழ்வுக்கு நன்மை தரும். ஆனால் பணமுடை இருந்து கொண்டே இருக்கும்; சதா வருந்திக் கொண்டே இருப்பார்கள். அவ்வளவாக விரும்பத்தக்க எண்ணிக்கை அல்ல.",
        "Verified against book p. 157.",
    ),
    83: (
        "AUSPICIOUS",
        "Bestows exalted office, universal reverence, royal luxury (Rajabhogam), and effortless triumph over all rivals, making the native a victorious leader.",
        "இந்த எண் மிக மேன்மையான பதவியையும், எல்லோரும் வணங்கும்படியான அந்தஸ்தையும், ராஜபோகமான வாழ்க்கையையும், எல்லோரையும் சுலபமாக வெல்லும் ஆற்றலையும் தரும்; வெற்றி வீரராய் விளங்குவர்.",
        "Verified against book p. 157.",
    ),
    92: (
        "AUSPICIOUS",
        "Confers gains of gold, wealth, and land along with Yoga Siddhi. Through mindful observation of the incoming and outgoing breath (Prana), it unlocks the secrets of Khechari Siddhi.",
        "பொன், பொருள், பூமி லாபங்களும் யோக சித்தியும் இதனால் குறிக்கப்படுகின்றன. மூச்சை உள்ளே இழுத்தலையும் வெளியே விடுதலையும் கூர்ந்து கவனித்துப் பழகினால் ஆகாயத்தில் சஞ்சரிக்கும் சக்தியும் கேசரியின் இரகஸ்யங்களும் தெளிவாகப் புரியும்.",
        "Preserved Yoga Siddhi and Khechari Siddhi.",
    ),
    101: (
        "MIXED",
        "Brings greater assistance from government than from personal exertion, but suffers from frequent commercial stagnation; not considered highly auspicious.",
        "இந்தப் பெயருக்குச் சொந்த முயற்சியை விட அரசாங்கத்தின் உதவி அதிகம் இருக்கும். தொழில் மந்தம் அடிக்கடி நேரும்; இதை மிக சிலாக்யமாகக் கூறுவதற்கில்லை.",
        "Verified against book p. 157.",
    ),

    # --- CHAPTER 3: JUPITER (Root 3) — Compounds 3, 12, 21, 30, 39, 48, 57, 66, 75, 84, 93, 102 ---
    3: (
        "AUSPICIOUS",
        "Signifies industry, intelligence, and triumph. Bestows a happy life, steady step-by-step advancement, and abundant learning.",
        "உழைப்பையும், புத்திசாலித்தனத்தையும் வெற்றியையும் குறிக்கிறது. சந்தோஷமான வாழ்க்கையும் படிப்படியான முன்னேற்றமும் உண்டு; கல்வி மிகும்.",
        "Verified against book p. 179.",
    ),
    12: (
        "MIXED",
        "Endows captivating speech that leaves listeners in awe. They will gladly take on many hardships for the sake of others, and will toil primarily so that others may benefit.",
        "கேட்பவர் பிரமிக்கும்படியான பேச்சு இருக்கும். பிறருக்காகப் பல கஷ்டங்களையும் சந்தோஷத்துடன் ஏற்பர். பிறர் பிரயோஜனம் அடையவே உழைப்பர்.",
        "Verified sentence-by-sentence against book p. 179 (and W.V. = 12 initials example on p. 56; marked MIXED due to enduring hardship for others).",
    ),
    21: (
        "AUSPICIOUS",
        "Intently focused on personal happiness and gain. Though the early half of life is filled with trials and intense struggle, persistent effort and resourcefulness overcome every obstacle, leading to crowning success, happiness, and permanent high office in the second half of life.",
        "தன் சந்தோஷத்திலும் லாபத்திலுமே கண்ணும் கருத்துமாயிருப்பார்கள். வாழ்க்கையின் முன்பகுதி சோதனைகள் நிறைந்ததாக இருந்தாலும், வெகு பிரயாசையுடன் படிப்படியாக வாழ்க்கையின் உச்சஸ்தானத்தை அடைந்து விடுவர்; பின்பாதி வெற்றியும் சந்தோஷமும் நிரந்தரமான பதவியும் தரும்.",
        "Verified against book p. 179.",
    ),
    30: (
        "MIXED",
        "Denotes a deep thinker absorbed in the realm of ideas, possessing subtle intellect, far-sighted counsel, and fierce independence in action. Indifferent to mere financial gain, they accomplish difficult feats for inner satisfaction and easily understand and conquer the mind to attain Siddhis.",
        "சிந்தனா உலகிலேயே திளைப்பவராவார்; நுண்ணிய அறிவும் தீர்க்கமான யோசனையும் இருக்கும், இஷ்டம்போல் காரியங்களைச் செய்வர். திரவிய சம்பாதனையில் ஊக்கமிராது; தம் திருப்திக்காகவே கஷ்டமான காரியங்களையும் சாதிப்பர். மனதைச் சுலபமாக அறிந்து மனக்கட்டுப்பாட்டால் வரக்கூடிய சித்திகளை அடைவர்.",
        "Verified against book p. 179.",
    ),
    39: (
        "INAUSPICIOUS",
        "Despite tireless labour and reaching a high station, others appropriate the credit and fame due to them. Constant toil for others weakens their vitality and predisposes them to skin ailments.",
        "தீவிர உழைப்பாளிகளான இவர்கள் மேன்மையான நிலையை அடைந்த போதிலும் இவர்கள் அடைய வேண்டிய புகழை மற்றவர்கள் கொண்டுபோய் விடுவார்கள். பிறருக்காகவே உழைப்பதால் ஆரோக்கியம் குறைந்து சுலபமாக சரும வியாதிகள் பற்றிக் கொள்ளும்.",
        "Verified against book p. 180.",
    ),
    48: (
        "INAUSPICIOUS",
        "Inspires deep religious devotion and many public-spirited achievements, but attracts intense opposition in public affairs, severe trials, overambitious ventures beyond one's strength, and recurring reversals of fate.",
        "மத விஷயங்களில் அதிக சிரத்தை ஏற்படும்; பொது நலத்துக்கான அநேகக் காரியங்களைச் சாதிப்பர். ஆயினும் பொதுக் காரியங்களில் விசேஷ எதிர்ப்பும் அதிக சோதனையும் ஏற்படும்; சக்திக்கு மிஞ்சிய காரியங்களில் இறங்குவதால் விதி சதா சதி செய்யும்.",
        "Verified against book p. 180.",
    ),
    57: (
        "INAUSPICIOUS",
        "Grants success at the outset, but ends in negligence, retreat, and sudden stagnation—causing an ordinary person who rose to prominence to fall back into obscurity.",
        "ஆரம்பத்திலே வெற்றியை அளிக்கும் இவ்வெண் முடிவில் அசிரத்தையையும் பின் வாங்குதலையும் குறிக்கிறது. வேகமாக முன்னேறிய வாழ்க்கை சட்டென நின்றுவிடும்; சாமான்யர் பிரமுகராகிப் பின்னர் சாமான்யராகி விடுவர்.",
        "Fixed OCR 'ெோமோன் ர்' -> 'சாமான்யர்' on book p. 180.",
    ),
    66: (
        "AUSPICIOUS",
        "Bestows spellbinding oratorical power, mastery in the fine arts, government patronage, and a luxurious, prosperous life.",
        "பிரமிக்கத்தக்க பிரசங்க சக்தியையும், கலைகளில் தேர்ச்சியையும், அரசாங்க ஆதரவையும், சுகபோக வாழ்க்கையையும் இவ்வெண் குறிக்கிறது.",
        "Verified against book p. 180.",
    ),
    75: (
        "AUSPICIOUS",
        "Brings sudden fame, a wide circle of friends, unexpected elevation to eminence, effortless fame and comfort, poetic genius (Kavitha Sakti), and distinction as an author.",
        "திடீரெனப் புகழ் ஏற்படும்; வெகு சீக்கிரத்தில் அநேக நண்பர்களை அடைந்து எதிர்பாராதபடி பிரமுகராவார். புகழும் சுகமும் தேடி வந்தடையும்; கவிதா சக்தி தோன்றும், நூலாசிரியர் ஆவார்.",
        "Verified against book p. 181.",
    ),
    84: (
        "MIXED",
        "Early life is marked by sorrow, needless enmities, anxiety, flagging drive, and unrewarded effort, though travel and spiritual pursuits bring modest progress. Makes one an ardent, uncompromising striver who achieves rare feats only if birth numbers are strong.",
        "ஆரம்ப வாழ்க்கை துயரமானதாகவும் வீண் விரோதங்களும் கவலையும் நிறைந்ததாகவும் இருக்கும். முயற்சிக்குத் தகுந்த பலனின்றி ஊக்கம் குறையும்; பிரயாணத்தாலும் ஆன்மீகத் துறையிலும் சிறிது முன்னேற்றம் உண்டு. தீவிரவாதியாவார்; பிறந்த தேதி எண்கள் நன்றாக இருந்தால் செயற்கரிய காரியங்களைச் செய்வர்.",
        "Fixed mistranslation of 'தீவிரவாதியாவார்' ('ardent/uncompromising striver', NOT 'terrorist').",
    ),
    93: (
        "AUSPICIOUS",
        "Confers the power to accomplish marvellous deeds, expansive worldly wisdom, fulfilment of desires, renown through composing epics and dramas, high honour, and profits across multiple enterprises.",
        "அற்புதமான காரியங்களைச் சாதிக்கும் வல்லமை மிகும். உலக அறிவு மிகும்; ஆசைகள் நிறைவேறும். காவிய நாடகங்களை இயற்றிப் புகழ் அடைவர்; கௌரவமும் பல தொழில்களிலும் லாபமும் உண்டு.",
        "Verified against book p. 181.",
    ),
    102: (
        "INAUSPICIOUS",
        "Signifies success at the beginning, fatigue in the middle, and confusion at the close; not a particularly favourable compound number.",
        "ஆரம்பத்தில் வெற்றியையும் நடுவில் சோர்வையும் முடிவில் சிறிது குழப்பத்தையும் இது குறிக்கும்; அவ்வளவு சிலாக்கியமானதல்ல.",
        "Verified against book p. 181.",
    ),

    # --- CHAPTER 4: RAHU (Root 4) — Compounds 4, 13, 22, 31, 40, 49, 58, 67, 76, 85, 94, 103 ---
    4: (
        "INAUSPICIOUS",
        "As a single-digit name total, 4 denotes a widely known person or product, but lacks fortune commensurate with its fame. Brings groundless fears, illness, opposition, and subservience to others' words despite one's own knowledge.",
        "சிறு பெயராக 4 வரும்படியாக இருந்தால் அது வியாபகமான மனிதரையோ பொருளையோ குறிப்பதாகும்; ஆனால் புகழுக்கேற்ற அதிர்ஷ்டம் இருக்காது. வீண் பயங்களும் நோயும் எதிர்ப்பும் இருந்துகொண்டே இருக்கும்; எல்லாம் தெரிந்தவராக இருந்தும் பிறர் சொல்லுக்கு அடங்கியே வாழ நேரும்.",
        "Verified against book pp. 200-201.",
    ),
    13: (
        "INAUSPICIOUS",
        "A number of upheaval and sorrow (exemplified by the trials of Lord Rama's exile despite his divinity). Compels one to punish others against one's wish, brings unexpected domestic grief and anxiety through women, and remains full of agitation even if high station is reached.",
        "இப்பெயரின் பலனை அறிய இதிகாச புருஷனும் தெய்வமுமான இராமனே சரியான உதாரணமாகும். தான் விரும்பாவிடினும் பலரைத் தண்டிக்க நேரும்; எதிர்பாராத துயரச் சம்பவங்களும் ஸ்திரீகளால் கவலையும் கஷ்டமும் ஏற்படும். மேலான அந்தஸ்துக்கு உயர்ந்தாலும் சதா கவலையும் சஞ்சலமும் தரும்.",
        "Verified against book p. 201.",
    ),
    22: (
        "INAUSPICIOUS",
        "Excites turbulent passions and draws the mind toward gambling, contests, or self-serving company, yet they are capable administrators who build high-level enterprises and weather hardship without panic. Favourable birth numbers bring victory; even without them, they manage to avoid total ruin, though scandal or loss of reputation is common.",
        "இது உணர்ச்சிகளை அதிகம் தூண்டிவிடும்; பந்தயங்கள், போட்டிகள், சூதாட்டங்களில் துணிந்து இறங்குவர். சிறந்த நிர்வாகிகளாகையால் உயர்ந்த முறையில் தொழிலமைத்து எந்தக் கஷ்டம் வரினும் கலங்காமல் சமாளித்துக் கொள்வர். பிறந்த தேதி எண்கள் நன்றாக இருந்தால் வெற்றி கிட்டும்; இல்லையேல் முழுத்தோல்வி அடையாமல் சமாளித்தாலும் அபகீர்த்தி ஏற்படுவது சகஜம்.",
        "Verified against book pp. 201-202.",
    ),
    31: (
        "MIXED",
        "Indifferent to profit and loss, valuing personal freedom above all. Drawn to mesmerism/psychic sciences (Manovasyam), astrology, and Vedanta. Even when Karya Siddhi brings victory, they derive little joy and walk away from its fruits. Prone to losing or renouncing everything around age 31 before recovering by age 37; life's end arrives suddenly (though intuitively sensed beforehand), and high office is attained only if the birth number is 1.",
        "இவர்களுக்கு லாபம் நஷ்டம் என்பதில்லை; சுதந்திரமே லக்ஷ்யமாக இருக்கும். மனோவசியம், ஜோதிடம், வேதாந்தம் முதலிய சாஸ்திரங்களில் ஈடுபாடு உண்டாகும். காரிய சித்தியால் வெற்றி கிட்டினபோதும் அதனால் பயனடையாமல் விட்டு விடுவர். 31-வது வயதில் எல்லாவற்றையும் துறக்க அல்லது இழக்க நேர்ந்து 37 வயதில் மீண்டும் பழைய நிலையை அடைவர்; முடிவும் திடீரென வரும் (தமது முடிவைச் சூசகமாக உணர்வர்). பிறந்த தேதி 1 ஆனால் மாத்திரம் பெரும் பதவிகள் கிட்டும்.",
        "Verified against book p. 202.",
    ),
    40: (
        "INAUSPICIOUS",
        "Initially brings unexpected influential friends, high authoritative office, honours, jewels, and property, but negative traits surface, accumulated wealth is ruined, and life ends in severe entanglement, futility, and a tragic/dreadful end.",
        "எதிர்பாராத நண்பர்களையும், பெரிய அந்தஸ்தையும் அதிகார உத்தியோகத்தையும் ஆபரண சேர்க்கையையும் அளித்தாலும், முடிவில் சேர்த்த செல்வமும் நாசமாகி வாழ்க்கையில் பலவித சிக்கல்கள் ஏற்பட்டுப் பிரயோசனமற்றதாகிவிடும்; முடிவு கோரமாக இருக்கும்.",
        "Verified against book p. 203.",
    ),
    49: (
        "MIXED",
        "Brings wealth pouring in like a waterfall, tempestuous fame, extensive travels, and lasting landed property, but also sudden accidents in equal measure. Favourable only when supported by strong birth numbers; otherwise, the native faces public contempt and a tragic end.",
        "இவ்வெண் பெயராக வந்தால் வாழ்க்கையில் செல்வம் நீர்வீழ்ச்சி போல் வரும்; புயல்போல வேகத்துடன் புகழ் பரவும், நிலையான சொத்துக்கள் கிடைக்கும். ஆயினும் திடீரென அதிர்ஷ்டம் அடிக்கும் அளவுக்கு விபத்துக்களும் எதிர்பாராதபடி வரும்; பிறந்த தேதி எண்கள் நன்றாக இருந்தால் மட்டுமே அதிர்ஷ்டகரமானதாக இருக்கும், இல்லாவிடில் பிறரால் வெறுக்கப்பட்டு கோரமான முடிவை அடைவர்.",
        "Verified against book p. 203.",
    ),
    58: (
        "MIXED",
        "Confers great renown, magnetic charm, Karya Siddhi (accomplishment of undertakings), rapid advancement, moral rectitude, and reformist zeal. Bestows high responsible office for those born under 4 or 8—though even when elevated, they may be compelled to perform distasteful duties and carry lingering inner anxiety—while causing gradual decline for other birth numbers.",
        "இவ்வெண் மிக்க பிரசித்தியையும் வசீகரத்தையும் தரும்; காரியசித்தி ஏற்படும், வாழ்க்கை வேகமாக முன்னேறும். ஆசாரசீலராகவும் சீர்திருத்த நோக்கம் உள்ளவராகவும் ஆவர். பிறந்த தேதி எண்கள் 4 அல்லது 8 ஆக இருந்தால் பொறுப்பு வாய்ந்த பெரிய பதவிகளை வகிப்பர் (விரும்பத்தகாத காரியங்களைச் செய்ய நேரும்; மனதில் ஏதாவது பயமிருக்கும்); வேறு எண்களில் பிறந்தவர்களுக்குப் படிப்படியாக இறக்கம் தரும்.",
        "Verified against book pp. 203-204.",
    ),
    67: (
        "MIXED",
        "Marks a gifted artist and tireless worker who enjoys the patronage of exalted personages, lofty creative imagination, and divine grace through love and purity, while needing to guard against infatuation and selfishness. However, this number yields no benefit to those outside the arts.",
        "இவ்வெண்ணால் குறிக்கப்படுவோர் சிறந்த கலைஞராகவும் சலியாத உழைப்பாளியாகவும் இருப்பர். மேலான நிலையில் உள்ளவர்களது ஆதரவும், உயர்ந்த கற்பனைகளும், அன்பும் தூய்மையும் மூலம் அருளும் எளிதில் கிட்டும்; ஸ்திரீ பிரமை மற்றும் சுயநலத்தைத் தவிர்க்க வேண்டும். மிக்க வசீகரத்தைத் தரும் இவ்வெண் கலைஞர் இல்லாதாருக்குப் பயனளிக்காது.",
        "Verified against book p. 204 (marked MIXED as it benefits only artists).",
    ),
    76: (
        "MIXED",
        "Causes sudden loss of wealth in personal affairs, yet brings prominence in philanthropic public works and extraordinary new ways of acquiring wealth and spiritual grace. However, they tend to commercialize their spiritual grace, and in old age drift aimlessly, spending their days merely eating and sleeping.",
        "இவ்வெண் பெயரில் உடையவர் திடீரெனப் பொருளை இழக்க நேர்ந்தாலும், பரோபகாரமான பொதுக் காரியங்களில் வெற்றியும் அதிசயப்படும்படியான புது முறைகளில் செல்வமும் அருளும் உண்டாகும். ஆயினும் அருளைப் பொருளாக்கி விடுவார்கள்; பின் வயதில் என்ன செய்வதென்று தெரியாமல் உண்டு உறங்கி வாழ்நாளைக் கழிப்பர்.",
        "Verified against book pp. 204-205.",
    ),
    85: (
        "AUSPICIOUS",
        "Signifies one who rises through perseverance to triumph over adversity, relieves the sufferings of others with compassion, pioneers new ideas in religion and nature, and attains universal reverence and fame in medicine or public service.",
        "கஷ்டப்பட்டு முன்னேறித் தீமைகளை வெல்பவரை இவ்வெண் குறிக்கிறது. பிறர் கஷ்டங்களை அன்புடன் நீக்குவர்; மதம், இயற்கை சம்பந்தமான புதுக் கருத்துக்களை வெளியிடுவர். வைத்தியத் தொழிலாலும் பிரசித்தராகி எல்லோராலும் வணங்கப்படும் பதவி ஏற்படும்.",
        "Verified against book p. 205.",
    ),
    94: (
        "AUSPICIOUS",
        "Though personal comfort and fame fluctuate frequently, this fortunate number denotes a benefactor of humanity who accomplishes broad social reforms and noble deeds whose fame endures long after their lifetime.",
        "இவ்வெண் உள்ளோர் உலகிற்கு அநேக நன்மைகளை அளித்துப் பொதுவான சமூக சீர்திருத்தங்களைச் செய்வர். சுக வாழ்க்கையும் புகழும் அடிக்கடி ஏற்பட்டு மாறினாலும், வாழ்நாளுக்குப் பின்னரும் நீடிக்கும் நற்செய்கைகளைக் குறிப்பதால் இது அதிர்ஷ்டகரமான எண்ணாகும்.",
        "Verified against book p. 205.",
    ),
    103: (
        "AUSPICIOUS",
        "A fortunate name number that brings financial advancement first, followed by a change of profession, healthy competition, and an auspicious, blessed conclusion to life.",
        "இப்பெயரும் அதிர்ஷ்டமானதே. முதலில் செல்வநிலையில் முன்னேற்றம் ஏற்பட்டுப் பிறகு தொழிலில் மாற்றமும் போட்டியும் உண்டானாலும், வாழ்க்கை முடிவு மங்களகரமாக அமையும்.",
        "Verified against book p. 205.",
    ),

    # --- CHAPTER 5: MERCURY (Root 5) — Compounds 5, 14, 23, 32, 41, 50, 59, 68, 77, 86, 95, 104 ---
    5: (
        "AUSPICIOUS",
        "Bestows public attraction and mass appeal (Janavasyam), a comfortable life, fame, and elevated standing. Establishes a very majestic, stately, and commanding lifestyle. Circumstances will lead one to spend lavishly and generously. One must make a conscious effort to persevere with single-minded focus.",
        "ஜன வஸ்யத்தையும் சுக வாழ்க்கையையும் புகழையும், உயர்ந்த அந்தஸ்தையும் அளிக்கும். மிக்க கம்பீரமான வாழ்க்கை அமையும். தாராளமாகச் செலவு செய்யும்படி நேரும். விடாமுயற்சியும், மன ஒருமையும் உடையவராக இருக்க முயற்சி செய்ய வேண்டும்.",
        "Verified sentence-by-sentence against book p. 231.",
    ),
    14: (
        "AUSPICIOUS",
        "Well-suited for business and commerce. Those bearing this number are always surrounded by people, bustling crowds, and a wide variety of goods and merchandise. Ventures across all types of trade prosper, bringing daily interaction with many people and constant travel. However, trusting others brings hardships and disappointments; hazards may arise from thunder, lightning, floods, and fire, and caution is needed when traveling in fast vehicles. Commercial products or brands totaling 14 enjoy strong public patronage. In love and marriage, one must deliberate calmly without haste to avoid certain disappointment. Overall, this is regarded as a very fortunate number.",
        "இப்பெயர் வியாபாரத்திற்கு ஏற்றது; எப்பொழுதும் ஜனக்கூட்டமும் பலவித சாமான்களும் சூழ்ந்திருப்பதையும், எல்லா விதமான வியாபாரங்களும் பலிதமடைவதையும், சதா சஞ்சாரத்தையும் தரும். பிறரை நம்புவதால் ஏமாற்றமும், இடி, மின்னல், வெள்ளம், நெருப்பு மற்றும் வேகமான வாகனங்களால் ஆபத்துக்களும் நேரிடுவதுண்டு. வியாபார சாமான்களும் 14 எண்ணில் அமைந்தால் பொதுஜனங்கள் மிகவும் ஆதரிப்பர். காதல், திருமணம் முதலிய விஷயங்களில் அவசரப்படாமல் நிதானமாக முடிவு செய்ய வேண்டும்; இது மிக அதிர்ஷ்டமான எண்ணாகவே காணப்படும்.",
        "Verified sentence-by-sentence against book p. 231 (verdict set to AUSPICIOUS per closing statement).",
    ),
    23: (
        "AUSPICIOUS",
        "Supreme among fortunate numbers, conferring Raja Vasyam (royal/governmental favour), protection from those in power, and unfailing success in every plan and ambitious undertaking. However, without pursuing ambitious goals, this immense fortune lapses into an ordinary, indolent life of comfort.",
        "இதையே எல்லா எண்ணிக்கைகளையும் விட அதிர்ஷ்டகரமானதென்று கூறவேண்டும். எடுத்த காரியத்திலெல்லாம் ஜெயமும், போட்ட திட்டங்களெல்லாம் சந்தேகமின்றி வெற்றியும், உயரிய பதவியில் இருப்போரின் ஆதரவும் பாதுகாப்பும் தரும் ராஜ வஸ்யம் மிகுந்த எண்ணாகும். ஆயினும் பெரு முயற்சிகளில் ஈடுபடாமலிருந்தால் சாமான்யராகிச் சோம்பல் நிறைந்த சுக வாழ்க்கையாக வாழ்வு முடிந்து விடும்.",
        "Verified against book p. 232.",
    ),
    32: (
        "AUSPICIOUS",
        "Celebrated as the 'Throne of Wisdom' (symbolized by the 32 steps of King Vikramaditya's throne). Attracts people of all walks of life, ensures lasting public support, inspires original ideas, and bestows wit, genius, and an ever-youthful appearance—provided one follows one's own counsel rather than others'. Fortune alternates continually between rise and fall.",
        "இதுவே 'அறிவின் பீடம்' என்று குறிப்பிடப்பட்டது (விக்கிரமாதித்த சிம்மாசனம் 32 படிகள் உடையது). விதவிதமான மனிதர்களைத் தன்னிடம் இழுத்துக் கொள்ளும் பொது ஜன ஆதரவும், சமயோசித புத்தியும், மேதாவிலாசமும், இளமை மாறாத தோற்றமும் தரும். பிறர் யோசனைப்படி நடவாமல் தன் மனதில் தோன்றுகிறபடியே நடந்து வந்தால் வாழ்க்கை அற்புதம் நிறைந்ததாக அமையும்; வாழ்வும் தாழ்வும் மாறி மாறி வந்து கொண்டே இருக்கும்.",
        "Verified against book pp. 232-233.",
    ),
    41: (
        "AUSPICIOUS",
        "Confers powerful Janavasyam (public magnetism) whereby all people respect and yield to the native's word. Makes one a victorious hero and idealist of world renown and intense drive for progress. Intoxicated by success, they boldly overextend beyond their strength, yet cleverly conceal any resulting failures from the world.",
        "இது ஜன வஸ்யத்தையும், இதனால் குறிக்கப்படுகிறவர்களின் சொல்லுக்கு யாவரும் அடங்குவதையும் குறிக்கிறது. வெற்றி வீரராகவும் லட்சியவாதியாகவும் உலகப் புகழ் கீர்த்தியுடனும் வாழ்வர். வெற்றிகள் அளிக்கும் போதையில் மயங்கித் தன் சக்திக்கு மிஞ்சிய காரியங்களில் துணிந்து இறங்கி விடுவார்கள்; அக்காரியங்களில் நேரும் தோல்வியைப் பிறர் அறியாவண்ணம் சாமர்த்தியமாக மறைத்து விடுவார்கள்.",
        "Verified against book p. 233 (and W.V. PANNATH = 41).",
    ),
    50: (
        "AUSPICIOUS",
        "Marks an extraordinarily intelligent investigator who attains peerless scholarship in learning, renown as a distinguished teacher or financial strategist, longevity, and special fortune after age 50.",
        "இந்த எண்ணால் குறிக்கப்படுவோர் மிதமிஞ்சின புத்திசாலியாகவும் எதையும் தீவிரமாக ஆராய்பவராகவும் கல்வி கேள்விகளில் நிகரில்லாப் புலமை உடையவராகவும் இருப்பர். பிரசித்த ஆசிரியர்களாகவோ பொருள் சம்பாதிப்பதில் வல்லவர்களாகவோ விளங்குவர்; 50 வயதுக்கு மேல் விசேஷ அதிர்ஷ்டமும் நீண்ட ஆயுளும் உண்டு.",
        "Verified against book pp. 233-234.",
    ),
    59: (
        "AUSPICIOUS",
        "Combines deep research acumen with sparkling wit and humour, making its natives masters of wit and humorous writing who gain wealth through the pen, immense public support, high office, and lasting fortune (though susceptible to nervous disorders and paralysis / Parisa Vayu unless healthy habits are maintained).",
        "ஆராய்ச்சியுடையவராக இருப்பதுடன் நகைச்சுவை ததும்ப எழுதும் எழுத்தாளர்களாகத் திகழ்வர்; எழுத்து மூலம் ஐஸ்வரியமும் பொதுஜன ஆதரவால் பெரும் பதவிகளும் நீடித்த அதிர்ஷ்டமும் உண்டாகும். நரம்பு சம்பந்தமான வியாதிகள், பாரிச வாயு முதலியவை ஏற்படக் கூடுமாகையால் நல்ல பழக்க வழக்கங்களுடன் இருக்க வேண்டும்.",
        "Verified against book p. 234.",
    ),
    68: (
        "INAUSPICIOUS",
        "Appears fortunate initially, but a promising start is abruptly halted by overambition and greed, leading to unachievable ventures and needless grief.",
        "இது ஓரளவு அதிர்ஷ்டமான எண்ணாகத் தென்பட்டாலும், ஆரம்பிக்கிற அதிர்ஷ்டகரமான வாழ்வு திடீரெனத் தடைப்பட்டு நின்றுவிடும். சாதிக்க முடியாத பெரிய காரியங்களில் இறங்கி வீணாக துக்கப்படுவார்கள்; பேராசையே இவர்கள் வாழ்க்கையைக் கெடுக்கிறது.",
        "Verified against book p. 234.",
    ),
    77: (
        "AUSPICIOUS",
        "Signifies self-effort, self-confidence, and industry. Bestows Janavasyam, profitable enterprises, great fame, a charming life, and foreign travel, yielding its fullest blessings when anchored in devotion to the Divine.",
        "சுய முயற்சியையும், தன்னம்பிக்கையையும், உழைப்பையும் குறிக்கிறது. ஜனவஸ்யம் லாபத்தைத் தரும்; பெரும் புகழும் வசீகர வாழ்க்கையும் அயல்நாட்டுப் பிரயாணங்களும் அமையும். தெய்வபக்தி இருந்தால்தான் இது பூரண பலனைத் தரும்.",
        "Verified against book p. 235.",
    ),
    86: (
        "AUSPICIOUS",
        "Denotes steady, step-by-step elevation earned through patient effort, merit, and the generous financial backing of wealthy patrons, culminating in accumulated wealth and a happy, comfortable life.",
        "இது மிக சிரமப்பட்டு படிப்படியாக முன்னேறுவதைக் குறிக்கும். யோக்கியதையும் அதற்கேற்ற ஆதரவும் உண்டு; செல்வந்தர்கள் பொருள் கொடுத்து ஆதரிப்பதால் பொருள் சேர்த்துச் சுகமாகவும் சந்தோஷகரமாகவும் வாழ்வர்.",
        "Verified against book p. 235.",
    ),
    95: (
        "AUSPICIOUS",
        "Signifies a disciplined life, heroic deeds, fame, wealth acquired through trading in novel goods of many kinds, eloquent public speaking, and wide publicity.",
        "இந்த எண் கட்டுப்பாடான வாழ்க்கையையும் வீரதீர செயல்களையும் புகழையும் குறிக்கிறது. பல தரப்பட்ட நூதன சாமான்கள் வியாபாரம் செய்வதால் பொருள் சேரும்; பிரசங்க சக்தி மிகும், விளம்பரம் ஏற்படும்.",
        "Verified against book p. 235.",
    ),
    104: (
        "MIXED",
        "Denotes a grand beginning to life followed by unexpected changes; accomplishes rare feats, leaving lasting fame above material accumulation.",
        "இந்த எண் கம்பீரமாக வாழ்க்கை ஆரம்பித்தலையும் பிறகு எதிர்பாராத மாறுதல்களையும் குறிக்கிறது. அரிய காரியங்களையும் சாதிப்பர்; புகழ்தான் மிஞ்சும்.",
        "Verified against book p. 235.",
    ),

    # --- CHAPTER 6: VENUS (Root 6) — Compounds 6, 15, 24, 33, 42, 51, 60, 69, 78, 87, 96, 105 ---
    6: (
        "MIXED",
        "Signifies a peaceful, contented, and steady life free from want, though as a standalone single digit it lacks great dynamic force.",
        "சாந்தமான வாழ்க்கை, குறைவற்ற வாழ்க்கை நிலை, திருப்தியான மனம், ஒரே நிதானமான வாழ்க்கை இவைகளை இவ்வெண் குறிக்கிறது. இவ்வெண்ணிற்குத் தனித்திருப்பதால் அதிக பலம் கிடையாது.",
        "Verified against book p. 254.",
    ),
    15: (
        "AUSPICIOUS",
        "While not a spiritually elevating number—as desire, anger, deceit, or growing selfishness can contaminate the mind—it is supreme for worldly and material prosperity. It confers successful execution, continual gain, personal charm, and persuasive eloquence (Vāk-chaturyam) to achieve any goal, drawing unfailing help and unmatched profits in professions driven by charm, the arts, or speech. When the native's Birth and Destiny numbers are also favourable, it grants fame and abundant worldly luxuries (bhoga-bhagyam).",
        "காரிய சித்தியையும், சதா லாபமடைவதையும், முக வசீகரமும் வாக்கு சாதுர்யமும் கொண்டு எக்காரியத்தையும் சாதித்துக் கொள்ளும் தன்மையையும் குறிக்கும். காமம், குரோதம், வஞ்சகம், சுயநலம் ஆகியவை மனதைக் கீழே இழுக்கக் கூடுமாதலால் இது மனதை மேன்மையாக்கும் புண்ணிய எண் அல்ல என்றபோதிலும், இகலோக வாழ்க்கைக்கு மிகச் சிறந்த எண்ணாகும். கலைகளாலும் பேச்சினாலும் நிகரற்ற லாபத்தையும், பிறந்த தேதி எண்கள் அதிர்ஷ்டகரமாக இருந்தால் புகழையும் போக பாக்கியங்களையும் தரும்.",
        "Verified sentence-by-sentence against book p. 254.",
    ),
    24: (
        "AUSPICIOUS",
        "Brings strong patronage from government, easy attainment of exalted offices, a marriage partner of higher station, and rapid promotion in uniformed or authoritative services such as the police and military.",
        "இந்த எண் உடையவர் அரசாங்கத்தால் மிகுந்த ஆதரவளிக்கப்பட்டு மிகப் பெரிய பதவிகளை வெகு சுலபமாக அடைவர். அந்தஸ்துக்கு மீறிய வண்ணமே வாழ்க்கைத் துணைவர் அமைவார்; போலீஸ், ராணுவம் முதலிய அதிகாரப் பதவிகளில் வெகு சீக்கிரம் முன்னேறுவர்.",
        "Verified against book p. 255.",
    ),
    33: (
        "AUSPICIOUS",
        "Honoured in Mantra Shastra as the number of Kubera (Lord of Wealth), signifying the simultaneous growth of spiritual grace (Arul) and material wealth (Porul). Bestows the grace of Parasakti, abundant grain wealth, mills, and water bodies (tanks/ponds), along with unfailing Lakshmi Kataksham.",
        "மந்திர சாஸ்திரங்களில் குபேரனது எண்ணாகக் குறிக்கப்படுகிறது இவ்வெண்; அருளும் பொருளும் ஒருங்கே வளர்வதைக் குறிக்கிறது. பராசக்தியின் கடாக்ஷத்திற்குப் பாத்திரமாகித் தனதான்ய விருத்தியும் (தானியக் குவியல்கள், மில்கள், தடாகங்கள்), குறைவற்ற செல்வமும், லக்ஷ்மீகரம் நிறைந்த ஐஸ்வர்யமும் குன்றாது அமையும்.",
        "Verified against book p. 255.",
    ),
    42: (
        "AUSPICIOUS",
        "Elevates even one born in poverty to high executive authority. Carries a streak of greed and reluctance to spend on personal comforts, yet possesses strong mental power and growing spiritual grace (reducing selfishness is said to relieve diabetes).",
        "இந்த எண் பெயரால் குறிக்கப்படுவோர் ஏழையானாலும் பெரிய அதிகார பதவியை அடைவார். பேராசை ஓரளவு காணப்படும்; சிக்கனத்தில் புத்தி செல்லும், சுக வாழ்க்கைக்காகப் பணம் செலவிடத் தயங்குவார். மனோ பலமும் அருளும் விருத்தியாகும் (சுயநலம் குறைந்தால் நீரிழிவு குணமாகும்).",
        "Verified against book p. 255.",
    ),
    51: (
        "AUSPICIOUS",
        "The most potent of the 6-series numbers, signifying 'Sudden Elevation' from obscurity to high office and fame. Fills body and mind with tireless, lion-like energy and abundant wealth, though one must avoid offending others so as not to provoke life-threatening enemies (Prana-bhayam).",
        "ஆறு எண்ணின் கீழ் காணும் எண்களில் இதுவே மிகவும் சக்தி வாய்ந்தது; 'திடீர் முன்னேற்றம்' இதனால் குறிக்கப்படுகிறது. சாமான்யராக இருந்தவர் பிரபலத்துடன் மிகப் பெரிய பதவிகளை வகிப்பர்; சோர்வையே அறியாத உழைப்பும் ஏராளமான பொருள் வரத்தும் உண்டாகும். பிராண பயத்தை விளைவிக்கக் கூடிய விரோதிகள் ஏற்படாமலிருக்கப் பிறர் மனதைப் புண்படுத்தாமல் நடப்பது நலம்.",
        "Verified against book p. 256.",
    ),
    60: (
        "AUSPICIOUS",
        "Signifies peace, wealth, artistic appreciation (Kala-rasika), gentle disposition, deep learning, eloquent speech, skill in debate, and a deeply happy family life.",
        "இவ்வெண் அமைதியையும், செல்வத்தையும், கலா ரஸிகத் தன்மையையும், சாந்தமான சுபாவங்களையும், ஆழ்ந்த அறிவையும் குறிக்கிறது. வாக்கு வன்மையும் வாதத் திறமையும் மிக சந்தோஷகரமான குடும்ப வாழ்க்கையும் ஏற்படும்.",
        "Verified against book p. 256.",
    ),
    69: (
        "AUSPICIOUS",
        "Makes the native an uncrowned monarch in whatever profession they pursue, conquering all rivals through self-effort and enjoying peerless wealth, majestic bearing, awe-inspiring status, generous emotionally driven spending, and unmatched eloquence.",
        "இவ்வெண்ணால் குறிக்கப்படுகிறவர் முடிசூடா விடினும், தான் எத்தொழில் புரியினும் அதில் மன்னராக விளங்குவார். சுய முயற்சியால் எல்லோரையும் வென்று நிகரற்ற பொருள்வரத்தும், கம்பீரமான தோற்றமும், அச்சம் கொள்ளத்தக்க அந்தஸ்தும் ஏற்படும்; உணர்ச்சி வசப்பட்டு மனத்திருப்திக்காகப் பணத்தை அள்ளி வீசுவார்கள். இணையற்ற பேச்சாற்றலும் மிக சௌகர்யமான வாழ்க்கையும் நடத்துவார்.",
        "Verified against book pp. 256-257.",
    ),
    78: (
        "AUSPICIOUS",
        "The noblest of the 6-series: bestows deep religious devotion, poetic genius (where Goddess Saraswati/Vani resides on the tongue), dedication to dharma and social service, Mantra Siddhi, universal respect, and effortless wealth (requiring prudence only to avoid losing all material wealth except spiritual grace).",
        "6 எண்ணால் குறிக்கப்படுகிறவர்களில் இவரே உத்தமர். சமயப் பற்றும், கேட்போர் மயங்கும்படியான கவிதா சக்தியும் (வாக்கிலே வாணி வீற்றிருப்பாள்), தர்ம ஸ்தாபிதம் மற்றும் சமூகசேவை நாட்டமும், மந்திரசித்தியும், சுலபமான பெரும் பொருள் வரவும் உண்டு. ஜாக்கிரதையாக இல்லாவிடில் அருளைத் தவிர மற்ற செல்வங்களை இழக்க நேரும்.",
        "Verified against book p. 257.",
    ),
    87: (
        "INAUSPICIOUS",
        "Confers occult powers over serpents and beasts, but draws wealth only through dark or illicit avenues and misleads the mind; rejected by the author as undesirable.",
        "இது ஸர்ப்பங்களையும் மிருகங்களையும் வசப்படுத்துதல் போன்ற ரகஸ்யமான சக்திகளைக் கொடுக்கக் கூடியதானாலும், தீய வழிகளிலே தான் பணம் சேரும்; தீய வழிகளில் செலுத்தக் கூடியதாதலால் விரும்பத்தக்கதல்ல.",
        "Verified against book p. 257.",
    ),
    96: (
        "AUSPICIOUS",
        "Bestows both abundant wealth (Aiswaryam) and scholarship simultaneously. Grants success in every aspiration, magnetic attraction (Akarshana Sakti), effortless mastery in the fine arts, and high good fortune.",
        "இது ஐஸ்வர்யத்தையும், கல்வியையும் ஒருங்கே அளிக்கவல்லது. நினைத்த காரியங்களிலெல்லாம் வெற்றியும், ஆகர்ஷண சக்தியும், சுலபமாகக் கலைகளில் தேர்ச்சியும் உண்டாகும்; மிக அதிர்ஷ்டகரமானதே.",
        "Fixed severe polarity inversion in Numerology_System.pdf (which turned positive #96 into negative 'not succeeded / difficult').",
    ),
    105: (
        "AUSPICIOUS",
        "Confers a fortunate life, contented circumstances, great fame, accumulated landed property, and virtuous progeny.",
        "இது அதிர்ஷ்டகரமான வாழ்க்கையையும், திருப்தியான சூழ்நிலைகளையும், பெரும் புகழையும் தரும். சொத்து சேரும்; நல்ல சந்ததியும் உண்டு.",
        "Verified against book p. 258.",
    ),

    # --- CHAPTER 7: KETU (Root 7) — Compounds 7, 16, 25, 34, 43, 52, 61, 70, 79, 88, 97, 106 ---
    7: (
        "MIXED",
        "As a standalone name number, 7 signifies lofty ideals, noble character, and growing spiritual grace, but brings unexpected changes and undertakings that shift before reaching completion.",
        "பெயரின் எண் ஏழு ஆக வந்தால் அது உயர்ந்த லட்சியத்தையும் மேன்மையான சுபாவங்களையும் குறிக்கும்; அருள் வளரும். ஆனால் எதிர்பாராத மாறுதல்கள் ஏற்பட்டு முயற்சிகள் சரியாக முடிவடையாமல் மாறிக் கொண்டேயிருக்கும்.",
        "Verified against book p. 273.",
    ),
    16: (
        "INAUSPICIOUS",
        "Signifies a rapid ascent followed by a sudden, headlong downfall (depicted in ancient emblems as a lofty tower shattered by lightning with a crowned king falling from its summit). If a name totals 16, it is essential to modify it. It does, however, spark novel and original imagination in writing.",
        "இது மிக வேகமாக முன்னேறுதலையும், திடீரென்று தலைகீழே விழுவதையும் குறிக்கிறது (இடிவிழுந்து சிதறும் கோபுரத்திலிருந்து அரசன் விழுவதைக் குறிக்கும்). பெயர் இந்த எண் வந்தால் மாற்றியமைத்துக் கொள்வது அவசியம். இந்த எண்ணால் எழுத்தில் புதுவிதமான கற்பனைகள் தோன்றும்.",
        "Verified sentence-by-sentence against book p. 274.",
    ),
    25: (
        "AUSPICIOUS",
        "Though early life is tested by trials and struggles at every step, triumphing over them refines the native like pure gold—bestowing self-confidence, spiritual elevation, public support, worldly wisdom, disciplined conduct, and immortal fame (exemplified by 'M.K. GANDHI' = 25).",
        "இந்த எண் முடிவில் நன்மை பயப்பதால் நன்மையானதென்று கருதலாம். பலவித சோதனைகளில் வெற்றி பெறுவதன் மூலம் தன்னம்பிக்கையும், ஆன்ம வளர்ச்சியும், ஜன ஆதரவும், விவகார ஞானமும் ஏற்பட்டு, உருக்க உருக்க மாசு தீர்ந்து மேலான மாற்றை அடையும் பொன் போல் வாழ்க்கை சோதனைகளுக்குப் பின் அமரத் தன்மையடையும்.",
        "Verified against book pp. 274-275.",
    ),
    34: (
        "MIXED",
        "Elevates personal merit and stature (Yogyatha) rather than granting effortless luck (Rasi). Reveals noble character and capability with charm, bringing easy wealth only if birth numbers are also fortunate; otherwise financial struggle and domestic deficiency arise, and one must strictly guard against romantic entanglements, alcohol, and intoxicants.",
        "இது யோக்யதையை உயர்த்தக்கூடியதேயன்றி ராசியானது அல்ல; பெயர் உடையவரின் மேன்மையான சுபாவங்களையும் சக்திகளையும் கவர்ச்சியுடன் வெளிப்படுத்தும். பிறந்த தேதி எண்ணும் அதிர்ஷ்டகரமாக இருப்பின் ஏராளமாகப் பணம் சம்பாதிப்பார்கள்; இல்லாவிடில் சிரமமும் குடும்பக் குறையும் ஏற்படும். மங்கையரிடமோ மதுவினிடமோ லாகிரி வஸ்துக்களிடமோ மனதைப் பறிகொடுக்காமல் ஜாக்கிரதையாக இருக்க வேண்டும்.",
        "Verified against book pp. 275-276.",
    ),
    43: (
        "INAUSPICIOUS",
        "A revolutionary vibration that brings sharp intellect (which continues to grow keener with age), eloquence, writing skill, and eventual fulfilment of ideals, yet provokes new enemies every minute, frequent resignation of posts, fierce struggles, and an unquiet life where victories yield little personal comfort or profit.",
        "இந்த எண் விசித்திரமானதாகும்; கற்பனா சக்தியும் பேச்சுத் திறமையும் எழுதும் ஆற்றலும் வயது ஏற ஏற அதிகரிக்கும் புத்திகூர்மையும் உண்டு. லட்சியங்கள் வெற்றியடைந்தாலும், நிமிஷத்திற்கு நிமிஷம் புதுப்புது விரோதிகளையும் உத்தியோக ராஜினாமாவையும் பெருந்தடைகளையும் உருவாக்கிச் சுயலாபமும் சுகமும் இன்றி நிம்மதியற்ற வாழ்வையுமே குறிக்கிறது.",
        "Verified against book p. 276.",
    ),
    52: (
        "MIXED",
        "Signifies revolutionary insight capable of solving any problem and inaugurating a new era for others; confers world renown and extraordinary spiritual powers if birth numbers are favourable, though personal life carries trials and ends abruptly while tasks remain.",
        "இந்த எண்ணும் புரட்சியைக் குறிக்கிறதே ஆகும். எப்பேர்ப்பட்ட பிரச்சனைக்கும் முடிவு சொல்லக்கூடிய புத்திமானாய், மற்ற மனிதர்களுடைய வாழ்க்கையில் ஒரு புதிய சகாப்தத்தை ஆரம்பிப்பவராவார். பிறந்த தேதி அதிர்ஷ்டகரமாக இருந்தால் உலகப் பிரசித்தி ஏற்படும்; சொந்த வாழ்க்கையில் அல்லல்கள் இருக்கும், செய்ய வேண்டிய காரியங்கள் இருக்கும் போதே வாழ்க்கை திடீரென முடியும்.",
        "Verified against book pp. 276-277.",
    ),
    61: (
        "MIXED",
        "Leads one to leave a comfortable settled life for independent new ventures; after alternating successes and setbacks, preserves health to attain high authoritative office and great fame in later life, though domestic life remains ordinary.",
        "சுகமாக அமைந்த வாழ்க்கையை விட்டு விட்டுத் தன்னிஷ்டப்படி புது முயற்சிகளில் ஈடுபடுவர். வெற்றி தோல்விகள் மாறி மாறி வந்தாலும், சரீர சுகத்தைக் காப்பாற்றிக் கொண்டால் பின் வயதில் பெரிய அதிகார பதவியும் பெரும் புகழும் ஏற்படும்; குடும்ப வாழ்க்கை விசேஷமாக இராது.",
        "Verified against book p. 277.",
    ),
    70: (
        "MIXED",
        "Makes the native an ardent, uncompromising striver facing early obstacles, disappointments, and hardships, followed in later life by sudden, meritorious success—provided birth numbers are strongly auspicious. Without supportive birth numbers, however, hardships threaten to overwhelm the native.",
        "இதனால் குறிக்கப்பெறுவோர் தீவிரவாதியாவார். ஆரம்பத்தில் தோல்விகளும் ஏமாற்றங்களும் சிரமங்களும் ஏற்பட்டாலும், பிறந்த தேதி எண்கள் மிக அதிர்ஷ்டகரமாக இருந்தால் பின் வயதில் வாழ்க்கை திடீரென வெற்றிகரமாகவும் புண்யகரமாகவும் மாறும்; இல்லாவிடில் கஷ்டங்கள் கர்த்தாவை மூழ்கடித்துவிடும்.",
        "Fixed 'தீவிரவாதியாவார்' -> 'ardent, uncompromising striver' on book p. 277.",
    ),
    79: (
        "AUSPICIOUS",
        "Though life begins in a waning phase of decline (Ksheena Dasha), extraordinary courage and skill bring rapid advancement, popular magnetism (Janavasyam), lasting victory, and secure prosperity (Kshema).",
        "வாழ்க்கை ஆரம்பத்தில் க்ஷீண தசை அடைந்தாலும், பின்னர் சாமர்த்தியத்தினாலும் மிதமிஞ்சின தீரத்தாலும் வேகமாக முன்னேற்றமடைவர். ஜன வசீகரமான வாழ்க்கையும், க்ஷேமமான நிலையும், நிலையான வெற்றியும் ஏற்படும்.",
        "Verified against book p. 278.",
    ),
    88: (
        "AUSPICIOUS",
        "Bestows high spiritual elevation, compassion, kindness, universal love toward all living beings (Jeevakarunya), and great renown.",
        "இவ்வெண்ணிற்கு ஆன்மீக உயர்வு உண்டு. மனதில் தயை, கருணை முதலான மேன்மையான தன்மைகள் விசேஷமாக விருத்தியாகும்; சகல ஜீவராசிகளிடத்தும் அன்பு பூண்டவராய் மிகுந்த கீர்த்திமானாக வாழ்வார்.",
        "Verified against book p. 278.",
    ),
    97: (
        "AUSPICIOUS",
        "Confers mastery in the Shastras and fine arts, special spiritual elevation, success in all undertakings, Lakshmi-kataksham, and admirable achievements.",
        "இவ்வெண் சாஸ்திரங்கள், கலைஞானங்களில் தேர்ச்சி தரும். விசேஷமான ஆன்மீக உயர்வும், சகலவிதமான முயற்சிகளும் வெற்றியும், லக்ஷ்மீகரமும், பிரமிக்கத்தக்க செய்கைகளும் அமையும்.",
        "Verified against book p. 278.",
    ),
    106: (
        "INAUSPICIOUS",
        "Brings unusual changes, mid-life entanglements, and intractable problems that diminish spiritual inclination and increase material craving; not a fortunate number.",
        "வாழ்க்கையில் விசேஷ மாறுதல்களும் நடு வயதில் பலவித சிக்கல்களும் ஏற்படும். சுலபத்தில் தீர்க்க முடியாத பெரும் பிரச்சனைகள் ஏற்பட்டு அருள் நாட்டம் குறைந்து பொருளாசை அதிகரிக்கும்; அதிர்ஷ்டகரமானதல்ல.",
        "Verified against book p. 278.",
    ),

    # --- CHAPTER 8: SATURN (Root 8) — Compounds 8, 17, 26, 35, 44, 53, 62, 71, 80, 89, 98, 107 ---
    8: (
        "MIXED",
        "As a single-digit name number, 8 grants great progress in spiritual life, but desires are slow to be fulfilled and worldly success comes only after intense struggle, unexpected hazards, and delays.",
        "இவ்வெண் பெயராக உடையவர் ஆன்மீக வாழ்க்கையில் பெரும் முன்னேற்றத்தை அடைவார். ஆனால் இச்சைகளும் இலேசில் கட்டுப்படாமல் வெற்றி தாமதப்பட்ட வண்ணமிருக்கும்; பெரும் போராட்டத்திற்குப் பிறகே வெற்றி ஏற்படும், எதிர்பாராத ஆபத்துக்கள் உண்டு.",
        "Verified against book pp. 306-307.",
    ),
    17: (
        "AUSPICIOUS",
        "Imparts Asuric (Rakshasa / demonic and fiercely relentless) qualities and reflects Saturn in full strength (as in its exaltation sign of Libra, the house of Venus/Sukracharya). Though tested by numerous trials and hardships, the native ignores defeat and fights back tirelessly again and again, ultimately conquering all opposition to attain Siddhis, abundant wealth, and enduring, world-famous renown.",
        "பெயர் இந்த எண்ணாக வந்தால் அசுரத் தன்மை உண்டாகும்; இது சனி பூர்ண பலத்துடன் விளங்குவதைக் குறிக்கிறது (துலா ராசியில் உச்சம் பெற்ற சனி போல்). பலவிதமான கஷ்டங்களுக்கும் சோதனைகளுக்கும் உள்ளானாலும் தோல்வியை அலட்சியம் செய்து சளைக்காமல் போராடி, முடிவில் எல்லா எதிர்ப்புகளையும் வென்று மிகுந்த சக்திமானாக வாழ்வார்; ஏராளமான ஐஸ்வரியமும் காலத்தினால் மங்காத புகழும் ஏற்படும்.",
        "Translated 'அசுரத் தன்மை' accurately as Asuric (Rakshasa/demonic) qualities and preserved Saturn's exaltation in Libra (book p. 307).",
    ),
    26: (
        "INAUSPICIOUS",
        "Signifies poverty in old age, fruitless struggles, heavy losses through friends and partners, confusion, failure, shortened longevity, and lethal enemies; only mild fortune (Yogam) appears in the final phase of life.",
        "இவ்வெண் வயோதிகத்தில் வறுமையையும் வீண் முயற்சிகளையும் நண்பர்களாலும் கூட்டாளிகளாலும் பெருத்த நஷ்டங்களையும் குறிக்கின்றது. தொட்டதெல்லாம் தோல்வியாகவே முடியும்; இவ்வெண் ஆயுளையும் குறைக்கும், கொலை செய்யக்கூடிய விரோதிகள் ஏற்படுவார்கள். கடைசி காலத்தில் கொஞ்சம் யோகமடிக்கும்.",
        "Verified against book pp. 307-308.",
    ),
    35: (
        "INAUSPICIOUS",
        "Appears fortunate on the surface, but causes heavy financial losses through partners and friends, sudden accidents, loss of wealth after reaching prominence, inclination toward earning money through unethical avenues, extravagant expenses, and chronic stomach ailments (though heart ailments may improve).",
        "இந்த எண் பார்வைக்கு அதிர்ஷ்டகரமாகவே தோன்றினாலும், கூட்டாளிகளாலும் நண்பர்களாலும் பெருத்த நஷ்டங்களும் எதிர்பாராத விபத்துக்களும் ஏற்படும்; பிரமுகராகிப் பொருளை இழப்பார்கள். தீய வழிகளில் பணம் சம்பாதிக்கத் துணைபுரியும்; தீராத வயிற்று நோயை உண்டாக்கும் (இருதய நோய்க்குக் குணம் தரும்).",
        "Verified against book p. 308.",
    ),
    44: (
        "INAUSPICIOUS",
        "Helps accumulate money easily through cinema theatres, printing presses, coal, iron, furniture, transport, or banking, yet the enterprise inevitably faces closure, fire hazards, structural collapse, government hostility, imprisonment, or severe illness.",
        "இவ்வெண் சுலபமாகப் பணம் சம்பாதிக்க உதவி புரிந்தாலும், தொழில் ஒருநாள் மூடப்பட்டு விடுவது நிச்சயம். தீயினால் ஆபத்தும், கட்டிடங்கள் இடிந்து விழுதலும், அரசாங்க விரோதமும் சிறை வாசமும் அல்லது உடலில் நோயும் ஏற்பட்டு வருத்தும்.",
        "Verified against book pp. 308-309.",
    ),
    53: (
        "MIXED",
        "Brings alternating victories and defeats in early life, with steadiness arriving as age advances. Endows the skill to turn defeat into victory, noble achievements, and prosperity in old age, provided birth numbers are favourable.",
        "ஆரம்பத்திலேயே வெற்றி தோல்விகளை அனுபவித்து வயது ஆக ஆக நிதானம் ஏற்படும். தோல்வியை வெற்றியாக்கிக் கொள்ளும் திறனுடைய இவர்கள் நன்மைக்கான காரியங்களைச் செய்து புகழடைவர்; பிறந்த தேதி எண்கள் நன்றாக இருந்தால் விருத்தாப்பியத்தில் யோகமுண்டு.",
        "Verified against book p. 309.",
    ),
    62: (
        "INAUSPICIOUS",
        "Confers great fame, major victories, and comfort, along with formidable intellectual acumen and mesmeric charm that captivates even enemies, yet intersperses grave perils, bitter enmities, family acrimony, and lack of domestic peace.",
        "இவ்வெண் மிகுந்த புகழையும் பெரும் வெற்றிகளையும் மூளை பலத்தையும் விரோதிகளும் மயங்கும் வசீகரத்தையும் தந்தாலும், பேராபத்துக்களும் தோல்வியும் உறவினரிடையே மனக்கசப்பும் குடும்பத்தில் சுகமின்மையும் இடையிடையே காணப்படும்.",
        "Verified against book pp. 309-310.",
    ),
    71: (
        "AUSPICIOUS",
        "Though causing various obstacles at the start of life, it subsequently bestows victory, wealth, and the wisdom to counsel others; may be regarded as a fortunate number.",
        "இவ்வெண் வாழ்க்கையின் ஆரம்பத்தில் பலவிதத் தடங்கல்களை ஏற்படுத்தினாலும் பின்னர் வெற்றியையும் செல்வத்தையும் தரும்; பலருக்குப் புத்தி சொல்லும் அறிவாளியாவார், அதிர்ஷ்டகரமானதாகக் கருதலாம்.",
        "Verified against book p. 310.",
    ),
    80: (
        "MIXED",
        "Possesses subtle spiritual and philosophical power capable of mastering nature and producing a life filled with miracles and comfort, though surrounded by life-threatening perils if birth numbers are weak.",
        "இவ்வெண் மிகவும் சூக்ஷ்மமான சக்திகளை உடையது; பிறந்த தேதி எண்கள் நன்றாக இராவிடில் பெருத்த ஆபத்துக்கள் வாழ்க்கையை முடித்துவிடக் கூடும். தத்துவ ஆராய்ச்சிகளில் ஈடுபட்டு இயற்கையை வெல்லக்கூடிய சக்தியும் அற்புதங்கள் நிறைந்த சுக வாழ்க்கையும் அமையும்.",
        "Verified against book p. 310 (marked MIXED due to life-threatening caveat when birth numbers are weak).",
    ),
    89: (
        "AUSPICIOUS",
        "After initial hardships, brings philanthropic mindedness, abundant landed estates, houses, jewels, beauty, wealth, and fearless speech and action. Early life may carry hazards from fire.",
        "நற்பலன்களைக் குறிக்கும் இவ்வெண்ணும் வாழ்க்கையின் ஆரம்பத்தில் சிரமங்களைத் தந்த பின் பரோபகார சிந்தையும், பூமி, வீடுகள், ஆபரணங்கள், அழகும் ஐஸ்வர்யமும், பயமற்ற வாழ்க்கையும் உண்டாகும். ஆரம்பத்தில் நெருப்பால் ஆபத்துக்கள் ஏற்படலாம்.",
        "Verified against book pp. 310-311.",
    ),
    98: (
        "INAUSPICIOUS",
        "Though intelligent like 71, the native's learning fails to shine, and life is filled with anxieties, longing, hardships, and chronic illness.",
        "71 எண்ணால் குறிக்கப்படுகிறவர் போலவே அறிவாளியாக இருந்த போதிலும் அறிவு பிரகாசம் ஏற்படாது; கவலைகள் நிறைந்த வாழ்க்கையும் ஏக்கமும் கஷ்டங்களும் தீராத நோய்களும் உண்டாகும்.",
        "Verified against book p. 311.",
    ),
    107: (
        "MIXED",
        "Brings fame, victory, wealth, and influence, but also entanglements through the opposite sex and a lack of personal comfort.",
        "இவ்வெண் பிரசித்தியையும் வெற்றியையும் கீர்த்தியையும் செல்வாக்கையும் தரும்; ஆயினும் ஸ்திரீகளால் (அல்லது புருஷர்களால்) சிக்கல்கள் ஏற்பட்டுச் செல்வம் இருந்தாலும் சுகம் கிடைக்காது.",
        "Verified against book p. 311.",
    ),

    # --- CHAPTER 9: MARS (Root 9) — Compounds 9, 18, 27, 36, 45, 54, 63, 72, 81, 90, 99, 108 ---
    9: (
        "AUSPICIOUS",
        "Signifies knowledge, vigour, long journeys, and courageous struggle against adverse circumstances, culminating in victory and a long, comfortable life after shattering all opposition.",
        "இது பெயர் எண்ணாக வந்தால் அறிவையும் ஆற்றலையும் நீண்ட பிரயாணங்களையும் குறிக்கும். சூழ்நிலைகளை எதிர்த்துப் போராடி எதிர்ப்புகளைத் தகர்த்து எறிந்த பின்னர் வெற்றியுடன் சுகமான நீண்ட வாழ்க்கை உண்டாகும்.",
        "Verified against book p. 332.",
    ),
    18: (
        "INAUSPICIOUS",
        "Signifies the eclipse of spiritual virtue by selfishness (likened to the 18-day Mahabharata war). Brings hardships, needless delays, conspiracies, dangerous enemies, and hazards from jealousy, deceit, fire, and weapons; undesirable.",
        "தெய்வீகத்தின் வீழ்ச்சியையும் சுயநல வளர்ச்சியையும் குறிக்கும் இவ்வெண் (18 நாள் பாரத யுத்தத்தைப் போல்) கஷ்டங்களையும், காரிய தாமதத்தையும், சூழ்ச்சிகளையும், ஆபத்தான எதிரிகளையும், நெருப்பு மற்றும் ஆயுதங்களால் ஆபத்தையும் குறிக்கும்; விரும்பத்தக்கதல்ல.",
        "Verified against book pp. 332-333.",
    ),
    27: (
        "AUSPICIOUS",
        "Signifies clear intellect, tireless industry, growing wealth, influence, and high executive authority (especially in uniformed services like the police and military, akin to 24). Inspires philanthropic deeds and confers spiritual merit and Mantra Siddhi.",
        "இவ்வெண் தெளிவான அறிவையும், இடையறாத உழைப்பையும், செல்வ விருத்தியையும், செல்வாக்கையும், அதிகார பதவிகளையும் குறிக்கிறது. போலீஸ், ராணுவம் போன்ற சீருடைப் பணிகளில் உச்ச ஸ்தானம் கிட்டும்; பரோபகாரச் செயல்களிலும் ஈடுபடுவர், ஆன்ம லாபமும் மந்திர ஸித்தியும் நிச்சயம் உண்டாகும்.",
        "Verified against book p. 333.",
    ),
    36: (
        "MIXED",
        "Elevates even a person of humble station to fame and affluence after moving away from their birthplace and travelling widely, though it creates domestic entanglements and surrounds the native with unfaithful associates.",
        "மிக்க சாமான்ய நிலையில் உள்ளவரையும் பிறந்த இடத்திலிருந்து தொலைவிலுள்ள பிரதேசங்களுக்குச் சென்ற பின் பிரசித்தராக்கிச் சீமானாக்கக் கூடியது; உயர் பதவியும் கிட்டும். ஆனால் குடும்ப வாழ்க்கையில் சிக்கல்களும் விசுவாசமில்லாதவர்களின் சூழலும் ஏற்படும்.",
        "Verified against book pp. 333-334.",
    ),
    45: (
        "AUSPICIOUS",
        "A highly fortunate number that lifts even those in distress to fame and high office. Confers renown through speech (Vāk), an engaging and ever-smiling demeanour even amidst inner trials, peerless standing in one's profession, wealth, comfort, and recovery from illness.",
        "இது மிக்க அதிர்ஷ்டகரமான எண்; கஷ்ட நிலையில் உள்ளவர்களும் பிரசித்தியையும் பெரிய பதவிகளையும் அடைவர். வாக்கினால் பிரசித்தி உண்டாகும்; உள்ளே குறை இருப்பினும் பிறர் அறியாவண்ணம் சிரிப்பு மாறாமல் வாழ்வர். தொழிலில் நிகரற்ற ஸ்தானமும், சுக வாழ்க்கையும், புகழும், செல்வமும், நோய் நீக்கமும் அளிக்கும்.",
        "Verified against book p. 334.",
    ),
    54: (
        "INAUSPICIOUS",
        "Brings step-by-step success, honour, fame, and wealth in the first half of life, but stubbornness, rash actions, and greed (the chief enemy of this number) risk losing everything before a modest recovery late in life without personal freedom.",
        "வாழ்க்கையின் முற்பகுதியில் விசேஷ கௌரவமும் புகழும் செல்வமும் ஏற்பட்டாலும், பிடிவாதமும் முன்யோசனையற்ற காரியங்களும் பேராசையும் எல்லாவற்றையும் இழக்கச் செய்யும்; கடைசி காலத்தில் ஓரளவு வெற்றி மறுபடி கிட்டினாலும் சுதந்திரம் இல்லாத வாழ்க்கை அமையும்.",
        "Verified against book pp. 334-335.",
    ),
    63: (
        "INAUSPICIOUS",
        "Though possessing fortunate power in general, when used as a name number it misdirects the intellect toward wrongful pursuits; classical texts state it is suited only to thieves, hence the author declines to elaborate.",
        "இதுவும் அதிர்ஷ்டகரமான எண்தான்; ஆனால் இந்த எண் பெயராக வந்தால் புத்தி நல்ல விஷயங்களில் செல்லாமல் தவறான காரியங்களில்தான் செல்லும். இஃது திருடர்களுக்கே உகந்ததென நூல்களில் காணப்படுவதால் இத்துடன் விட்டு விடுகிறேன்.",
        "Verified against book p. 335.",
    ),
    72: (
        "AUSPICIOUS",
        "The finest of all 9-series numbers: after childhood hardships, happiness blossoms once inner doubts are cast aside, bestowing enduring wealth, fame, and landed property that remains undiminished for generations—an especially fortunate number for merchants.",
        "9 எண்களிலேயே இதை மிகவும் சிறந்ததாகக் கருதலாம். பால்யத்தில் சிரமப்பட்ட போதிலும், சந்தேகங்களை நீக்கினால் சுகமும் நிலையான ஐஸ்வர்யமும் புகழும் உண்டாகும்; இவரால் தேடப்படுகிற சொத்துக்கள் பல தலைமுறைகளுக்கும் அழியாமல் இருக்கும் (வியாபாரிகள் கவனிக்க வேண்டிய எண்).",
        "Verified against book p. 335.",
    ),
    81: (
        "AUSPICIOUS",
        "Signifies a fortunate life with steady advancement, renown, wealth, and the opportunity to serve as a teacher or guide to many, provided one remains vigilant—otherwise fortune may reverse abruptly.",
        "இவ்வெண் அதிர்ஷ்டகரமான வாழ்க்கையைக் குறிக்கிறது; முன்னேற்றமும் கீர்த்தியும் பொருளும் கிட்டும், பலருக்கு ஆசிரியராக இருக்கும் வாய்ப்பு உண்டாகும். ஆனால் ஜாக்கிரதையாக இல்லாவிடில் அதிர்ஷ்டம் மாறிவிடும்.",
        "Verified against book p. 335.",
    ),
    90: (
        "MIXED",
        "Confers the full force of Number 9, enabling superhuman feats (Asura-prayatnam), certain victory, Kubera-like wealth, and fame, though it is not suited for those seeking quiet spiritual contemplation.",
        "இந்த எண் 9 எண்ணிற்குப் பூரண பலத்தைக் கொடுப்பதால் அசுரப் பிரயத்தனங்களைச் செய்து வெற்றி பெறுவார்கள்; ஐஸ்வர்யத்தில் குபேரனைப் போல ஆவார்கள், புகழும் உண்டாகும். அருள் நாட்டம் உடையவர்களுக்கு இவ்வெண் விரும்பத்தக்கதல்ல.",
        "Verified against book p. 336.",
    ),
    99: (
        "INAUSPICIOUS",
        "Though granting education, wealth, and comfort, as a name number it misdirects the intellect and attracts enmities and attacks from rivals; not an auspicious choice.",
        "கல்வி, பொருள், சுகம் உண்டானாலும், இவ்வெண் பெயராக வந்தால் புத்தியைத் தவறான வழிகளில் செலுத்தும்; விரோதங்களும் எதிரிகளால் தாக்கப்படுவதும் உண்டாகும்.",
        "Verified against book p. 336.",
    ),
    108: (
        "AUSPICIOUS",
        "Bestows exalted offices and Karya Siddhi (accomplishment of all undertakings), fulfilling every aspiration and inspiring extraordinary feats of physical endurance and adventure.",
        "இவ்வெண் பெரிய பதவிகளையும் காரிய சித்தியையும் தரவல்லது; எண்ணியபடியே எல்லாம் முடியும். நல்ல முயற்சிகளையும் அதற்கொத்த பலன்களையும் அசாத்தியமான சரீரப் பிரயாசை சாதனைகளையும் தரும் மிக்க அதிர்ஷ்டகரமான எண்ணாகும்.",
        "Verified against book p. 336.",
    ),
}


def digital_root(n: int) -> int:
    return ((n - 1) % 9) + 1


def validate_dataset() -> None:
    assert len(RULERS) == 9, f"Expected 9 rulers, got {len(RULERS)}"
    for r in range(1, 10):
        assert r in RULERS, f"Missing ruler {r}"
        assert RULERS[r]["en"].strip(), f"Empty English summary for ruler {r}"
        assert RULERS[r]["ta"].strip(), f"Empty Tamil summary for ruler {r}"

    expected_compounds = set(range(3, 109))
    actual_compounds = set(COMPOUNDS.keys())
    missing = expected_compounds - actual_compounds
    extra = actual_compounds - expected_compounds
    assert not missing, f"Missing compound numbers: {sorted(missing)}"
    assert not extra, f"Unexpected compound numbers: {sorted(extra)}"
    assert len(COMPOUNDS) == 106, f"Expected 106 compounds, got {len(COMPOUNDS)}"

    valid_verdicts = {"AUSPICIOUS", "MIXED", "INAUSPICIOUS"}
    for num, (verdict, en, ta, _note) in sorted(COMPOUNDS.items()):
        assert verdict in valid_verdicts, f"Invalid verdict {verdict} for #{num}"
        assert en.strip(), f"Empty English summary for #{num}"
        assert ta.strip(), f"Empty Tamil summary for #{num}"


def write_xml(xml_path: str) -> None:
    os.makedirs(os.path.dirname(xml_path), exist_ok=True)
    lines = [
        '<?xml version="1.0" encoding="UTF-8"?>',
        '<NumerologyReadings source="Athirsta Vignanam — Pandit Sethuraman" version="1.0">',
        '  <PlanetaryRulers>',
    ]
    for r in range(1, 10):
        info = RULERS[r]
        en_esc = saxutils.escape(info["en"])
        ta_esc = saxutils.escape(info["ta"])
        lines.append(f'    <Ruler number="{r}" planet="{info["planet"]}">')
        lines.append(f'      <Summary lang="en">{en_esc}</Summary>')
        lines.append(f'      <Summary lang="ta">{ta_esc}</Summary>')
        lines.append('    </Ruler>')
    lines.append('  </PlanetaryRulers>')
    lines.append('  <CompoundNumbers>')

    for num in range(3, 109):
        verdict, en, ta, _note = COMPOUNDS[num]
        root = digital_root(num)
        planet = PLANET_MAP[root]
        en_esc = saxutils.escape(en)
        ta_esc = saxutils.escape(ta)
        lines.append(
            f'    <Compound number="{num}" root="{root}" planet="{planet}" verdict="{verdict}">'
        )
        lines.append(f'      <Summary lang="en">{en_esc}</Summary>')
        lines.append(f'      <Summary lang="ta">{ta_esc}</Summary>')
        lines.append('    </Compound>')
    lines.append('  </CompoundNumbers>')
    lines.append('</NumerologyReadings>')
    lines.append('')

    with open(xml_path, "w", encoding="utf-8") as f:
        f.write("\n".join(lines))


def write_audit_md(audit_path: str) -> None:
    os.makedirs(os.path.dirname(audit_path), exist_ok=True)
    lines = [
        "# Athirsta Vignanam — Bilingual Extraction & Vedic Translation Audit Report",
        "",
        "- **Source Text**: Pandit Sethuraman, *Athirsta Vignanam* (*அதிர்ஷ்ட விஞ்ஞானம்*), Kovai Sakthi Publication (17th Edition, 2005; Original 1954)",
        "- **Generated Resource**: `resources/NumerologyReadings.xml`",
        "- **Coverage**: 9 Planetary Rulers (`1–9`) and 106 Compound Numbers (`3–108`)",
        "",
        "## 1. Locked Vedic / Jyotish & 1954 Classical Tamil Glossary",
        "",
        "| Original Tamil Term | Verified Vedic / English Rendering |",
        "|---|---|",
    ]
    for k, v in VEDIC_GLOSSARY.items():
        lines.append(f"| `{k}` | {v} |")

    lines.extend([
        "",
        "## 2. Planetary Rulers (`1–9`)",
        "",
        "| Root | Planet | Tamil Summary (*Athirsta Vignanam*) | Verified English Translation |",
        "|---|---|---|---|",
    ])
    for r in range(1, 10):
        info = RULERS[r]
        lines.append(f"| **{r}** | {info['planet']} | {info['ta']} | {info['en']} |")

    lines.extend([
        "",
        "## 3. Compound Numbers (`3–108`)",
        "",
        "| # | Root / Planet | Verdict | Tamil Text (*Athirsta Vignanam*) | Verified English Translation | Audit / Correction Note |",
        "|---|---|---|---|---|---|",
    ])
    for num in range(3, 109):
        verdict, en, ta, note = COMPOUNDS[num]
        root = digital_root(num)
        planet = PLANET_MAP[root]
        lines.append(
            f"| **{num}** | {root} ({planet}) | `{verdict}` | {ta} | {en} | {note} |"
        )
    lines.append("")

    with open(audit_path, "w", encoding="utf-8") as f:
        f.write("\n".join(lines))


def render_pages(pdf_path: str, out_dir: str) -> None:
    os.makedirs(out_dir, exist_ok=True)
    ranges = [
        ("ch1", 128, 134),
        ("ch2", 160, 163),
        ("ch3", 184, 187),
        ("ch4", 218, 223),
        ("ch5", 249, 254),
        ("ch6", 274, 278),
        ("ch7", 294, 299),
        ("ch8", 326, 333),
        ("ch9", 354, 358),
    ]
    for name, start, end in ranges:
        for p in range(start, end + 1):
            out_file = os.path.join(out_dir, f"{name}_pdf{p:03d}.png")
            subprocess.run(
                [
                    "gs",
                    "-dNOPAUSE",
                    "-dBATCH",
                    "-sDEVICE=png16m",
                    "-r300",
                    f"-dFirstPage={p}",
                    f"-dLastPage={p}",
                    f"-sOutputFile={out_file}",
                    pdf_path,
                ],
                check=True,
            )


def main() -> int:
    parser = argparse.ArgumentParser(description="Build NumerologyReadings.xml and audit report.")
    parser.add_argument("--render-pages", metavar="PDF_PATH", help="Optional path to Athirsta Vignanam PDF to render 300-DPI PNGs via Ghostscript")
    parser.add_argument("--out-dir", default="build/numerology_pages", help="Output directory for rendered PNGs")
    parser.add_argument("--xml-out", default="resources/NumerologyReadings.xml", help="Output XML path")
    parser.add_argument("--audit-out", default="spec/designs/numerology_translation_audit.md", help="Output Markdown audit path")
    args = parser.parse_args()

    if args.render_pages:
        render_pages(args.render_pages, args.out_dir)

    validate_dataset()
    write_xml(args.xml_out)
    write_audit_md(args.audit_out)
    print(f"Validated 9 Planetary Rulers and 106 Compound Numbers (3..108).")
    print(f"Wrote {args.xml_out} and {args.audit_out}.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
