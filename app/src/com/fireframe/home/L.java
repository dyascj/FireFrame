package com.fireframe.home;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

// Translations. The English text is the key: L.t("Apps") is "Apps" in English and whatever the table below
// says in German or French. A text with no entry stays English, so nothing breaks when one is missing.
// To add a language: add a column to the table, a case to code()/t()/locale(), and a choice in
// SettingsPages.SETTINGS, Welcome.STEPS and fireframe.sh.
// Ukrainian, this fork's own language, has its table in Uk.
final class L {
    private L() {}

    static String lang = "auto"; // "auto" follows the TV's language; or "en", "de", "fr", "uk". Set from the settings.
    // The TV's first language, set by the home screen (see UaHome.tvLanguage). Until then, Java's own: see tv().
    static Locale tv;

    static Locale tv() {
        return tv != null ? tv : Locale.getDefault();
    }

    static final Map<String, String> DE = new HashMap<>(), FR = new HashMap<>();
    static {
        String[][] m = {
            // French: \u00a0 is a no-break space, so a ":" never starts a line.
            {"Couldn't open that app", "Die App konnte nicht geöffnet werden", "Impossible d'ouvrir cette appli"},
            {"Couldn't open that", "Das konnte nicht geöffnet werden", "Impossible d'ouvrir cet élément"},
            {"← → Move", "← → Verschieben", "← → Déplacer"},
            {"↑ ↓ Menu", "↑ ↓ Menü", "↑ ↓ Menu"},
            {"Menu key: Folder with %s", "Menü-Taste: Ordner mit %s", "Touche Menu\u00a0: dossier avec %s"},
            {"Menu key: Into %s", "Menü-Taste: In %s", "Touche Menu\u00a0: dans %s"},
            {"OK Done", "OK Fertig", "OK Terminé"},
            {"Back Cancel", "Zurück Abbrechen", "Retour Annuler"},
            {"Remove from Home", "Von Home entfernen", "Retirer de l'accueil"},
            {"Add to Home", "Zu Home hinzufügen", "Ajouter à l'accueil"},
            {"App info", "App-Info", "Infos sur l'appli"},
            {"Removed from Home", "Von Home entfernt", "Retiré de l'accueil"},
            {"Added to Home", "Zu Home hinzugefügt", "Ajouté à l'accueil"},
            {"Apps", "Apps", "Applis"},
            {"Inputs", "Eingänge", "Entrées"},
            {"No HDMI inputs found", "Keine HDMI-Eingänge gefunden", "Aucune entrée HDMI détectée"},
            {"No HDMI signal. Press Back to return.", "Kein HDMI-Signal. Drücke die Zurück-Taste.",
                    "Aucun signal HDMI. Appuyez sur Retour."},
            {"Can't open this input. Press Back and try the TV's input menu.",
                    "Eingang nicht verfügbar. Drücke Zurück und wähle den Eingang am Fernseher.",
                    "Entrée indisponible. Appuyez sur Retour et essayez le menu des entrées du téléviseur."},
            {"Hold OK or press Menu to add an app to Home", "OK gedrückt halten oder Menü drücken, um eine App zu Home hinzuzufügen",
                    "Maintenez OK ou appuyez sur Menu pour ajouter une appli à l'accueil"},
            {"Your photo", "Dein Foto", "Votre photo"},
            {"Amazon's home screen isn't available", "Amazons Startbildschirm ist nicht verfügbar",
                    "L'écran d'accueil d'Amazon n'est pas disponible"},
            {"FireFrame settings", "FireFrame-Einstellungen", "Paramètres FireFrame"},
            {"Fire TV settings", "Fire-TV-Einstellungen", "Paramètres Fire TV"},
            {"TV settings", "TV-Einstellungen", "Paramètres TV"},
            {"Amazon home screen", "Amazon-Startbildschirm", "Écran d'accueil Amazon"},
            {"Update to FireFrame %s", "Auf FireFrame %s aktualisieren", "Mettre à jour vers FireFrame %s"},
            {"Downloading FireFrame %s…", "FireFrame %s wird geladen…", "Téléchargement de FireFrame %s…"},
            {"Couldn't download the update. Check the Wi-Fi and try again.", "Das Update konnte nicht geladen werden. Prüfe das WLAN und versuche es noch einmal.",
                    "Impossible de télécharger la mise à jour. Vérifiez le Wi-Fi et réessayez."},
            {"FireFrame %s is out. Update it from Settings, top right.", "FireFrame %s ist da. Aktualisiere es in den Einstellungen oben rechts.",
                    "FireFrame %s est disponible. Mettez-le à jour dans les Paramètres, en haut à droite."},
            {"FireFrame couldn't update: %s", "FireFrame konnte sich nicht aktualisieren: %s", "Échec de la mise à jour de FireFrame\u00a0: %s"},
            {"This FireFrame was signed by someone else, so Android can't update it from the releases. Install the release APK once, or build and publish your own.", "Dieses FireFrame wurde von jemand anderem signiert, deshalb kann Android es nicht aus den Releases aktualisieren. Installiere die Release-APK einmal oder baue und veröffentliche dein eigenes.",
                    "Ce FireFrame a été signé par quelqu'un d'autre, donc Android ne peut pas le mettre à jour depuis les versions publiées. Installez une fois l'APK officiel, ou compilez et publiez le vôtre."},
            {"Updates", "Updates", "Mises à jour"},
            {"Check for updates", "Nach Updates suchen", "Rechercher des mises à jour"},
            {"Automatic update check", "Automatische Update-Suche", "Recherche automatique"},
            {"Install update", "Update installieren", "Installer la mise à jour"},
            {"Checking…", "Suche…", "Recherche…"},
            {"Up to date", "Aktuell", "À jour"},
            {"Update available: %s", "Update verfügbar: %s", "Mise à jour disponible\u00a0: %s"},
            {"Check failed", "Suche fehlgeschlagen", "Échec de la recherche"},
            {"Downloading…", "Wird geladen…", "Téléchargement…"},
            {"Couldn't download", "Download fehlgeschlagen", "Échec du téléchargement"},
            {"Confirm on the TV", "Am Fernseher bestätigen", "Confirmer sur le téléviseur"},

            {"Settings", "Einstellungen", "Paramètres"},
            {"Language", "Sprache", "Langue"},
            {"Auto", "Automatisch", "Automatique"},
            {"Clock", "Uhr", "Horloge"},
            {"12-hour", "12 Stunden", "12 heures"},
            {"24-hour", "24 Stunden", "24 heures"},
            {"Date", "Datum", "Date"},
            {"Weather", "Wetter", "Météo"},
            {"Weather city", "Wetter-Stadt", "Ville pour la météo"},
            {"City name on Home", "Stadt auf dem Startbildschirm", "Nom de la ville sur l'accueil"},
            {"Temperature", "Temperatur", "Température"},
            {"Slideshow", "Diashow", "Diaporama"},
            {"Glass", "Glas", "Teinte du verre"},
            {"On", "An", "Activé"},
            {"Off", "Aus", "Désactivé"},
            {"Not set", "Nicht gesetzt", "Non définie"},
            {"1 min", "1 Min.", "1 min"},
            {"5 min", "5 Min.", "5 min"},
            {"15 min", "15 Min.", "15 min"},
            {"1 hour", "1 Std.", "1 h"},
            {"Light", "Hell", "Légère"},
            {"Normal", "Normal", "Normale"},
            {"Dark", "Dunkel", "Sombre"},
            {"Looking up…", "Suche…", "Recherche…"},
            {"Couldn't find that city. Check the Wi-Fi and the spelling.", "Die Stadt wurde nicht gefunden. Prüfe das WLAN und die Schreibweise.",
                    "Ville introuvable. Vérifiez le Wi-Fi et l'orthographe."},
            {"Weather: %s", "Wetter: %s", "Météo\u00a0: %s"},
            {"Open FireFrame from the app list to type text.", "Öffne FireFrame aus der App-Liste, um Text einzugeben.",
                    "Ouvrez FireFrame depuis la liste des applis pour saisir du texte."},
            {"Type a name and press OK", "Namen eingeben und OK drücken", "Saisissez un nom et appuyez sur OK"},
            {"Dock size", "Dock-Größe", "Taille du dock"},
            {"Compact", "Kompakt", "Compacte"},
            {"Dynamic dock", "Dynamisches Dock", "Dock dynamique"},
            {"Dock alignment", "Dock-Ausrichtung", "Alignement du dock"},
            {"Left", "Links", "Gauche"},
            {"Center", "Mitte", "Centré"},
            {"Dock style", "Dock-Stil", "Style du dock"},
            {"Glass bar", "Glasleiste", "Barre en verre"},
            {"Separate tiles", "Einzelne Kacheln", "Tuiles séparées"},
            {"App icons", "App-Symbole", "Icônes des applis"},
            {"Icon processing preview", "Vorschau der Symbolverarbeitung", "Aperçu du traitement des icônes"},
            {"Default", "Standard", "Par défaut"},
            {"White (Beta)", "Weiß (Beta)", "Blanc (bêta)"},
            {"Hold OK or press Menu to switch between white and default icons.", "Halte OK gedrückt oder drücke Menü, um zwischen weißen und Standardsymbolen zu wechseln.",
                    "Maintenez OK ou appuyez sur Menu pour choisir l'icône blanche ou celle par défaut."},
            {"Use White (Beta) for this app", "Weiß (Beta) für diese App nutzen", "Utiliser Blanc (bêta) pour cette appli"},
            {"Revert to default app icon", "Standardsymbol wiederherstellen", "Rétablir l'icône par défaut"},
            {"White", "Weiß", "Blanc"},
            {"In colour", "Farbig", "En couleur"},
            {"Down opens all apps", "Nach unten öffnet alle Apps", "Bas ouvre toutes les applis"},
            {"Background", "Hintergrund", "Arrière-plan"},
            {"Night mode", "Nachtmodus", "Mode nuit"},
            {"Dock and apps", "Dock und Apps", "Dock et applis"},
            {"Wallpaper source", "Hintergrundquelle", "Source du fond d'écran"},
            {"All", "Alle", "Toutes"},
            {"Built-in", "Mitgeliefert", "Images intégrées"},
            {"My photos", "Meine Fotos", "Mes photos"},
            {"Wikimedia daily", "Wikimedia-Bild des Tages", "Wikimedia du jour"},
            {"NASA daily", "NASA-Bild des Tages", "NASA du jour"},
            {"Manual", "Manuell", "Manuel"},
            {"Schedule", "Zeitplan", "Programmé"},
            {"Night strength", "Nachtmodus-Stärke", "Intensité du mode nuit"},
            {"Weak", "Schwach", "Faible"},
            {"Medium", "Mittel", "Moyenne"},
            {"Strong", "Stark", "Forte"},
            {"Also in other apps (Beta)", "Auch in anderen Apps (Beta)", "Aussi dans les autres applis (bêta)"},
            {"Night from", "Nacht ab", "Début de la nuit"},
            {"Night until", "Nacht bis", "Fin de la nuit"},
            {"Labels", "Beschriftung", "Noms des applis"},
            {"Always", "Immer", "Toujours"},
            {"Only when selected", "Nur bei Auswahl", "Seulement à la sélection"},
            {"Recently used apps", "Zuletzt genutzte Apps", "Applis récentes"},
            {"Recently used", "Zuletzt genutzt", "Récemment utilisées"},
            {"All apps", "Alle Apps", "Toutes les applis"},
            {"Uninstall", "Deinstallieren", "Désinstaller"},
            {"Night mode on", "Nachtmodus an", "Mode nuit activé"},
            {"Night mode off", "Nachtmodus aus", "Mode nuit désactivé"},
            {"FireFrame is paused after repeated crashes. Open it from the app list to turn it back on.", "FireFrame ist nach wiederholten Abstürzen pausiert. Öffne es über die App-Liste, um es wieder einzuschalten.",
                    "FireFrame est en pause après plusieurs plantages. Ouvrez-le depuis la liste des applis pour le réactiver."},
            {"Clock size", "Uhrgröße", "Taille de l'horloge"},
            {"Small", "Klein", "Petite"},
            {"Large", "Groß", "Grande"},
            {"Never", "Nie", "Jamais"},
            {"App names in the drawer", "App-Namen in der Übersicht", "Noms dans la liste des applis"},
            {"Quick menu (Beta)", "Schnellmenü (Beta)", "Menu rapide (bêta)"},
            {"Fire TV settings in Ukrainian (Beta)", "Fire-TV-Einstellungen auf Ukrainisch (Beta)", "Paramètres Fire TV en ukrainien (bêta)"},
            {"Block Amazon home screen", "Amazon-Startbildschirm sperren", "Bloquer l'accueil Amazon"},
            {"Profiles", "Profile", "Profils"},
            {"Sleep", "Ruhemodus", "Veille"},
            {"Mirror display", "Display duplizieren", "Recopie de l'écran"},

            {"Setup guide", "Einrichtungsassistent", "Guide de configuration"},
            {"OK Choose  ·  Back Leave the guide", "OK Auswählen  ·  Zurück Assistent verlassen", "OK Choisir  ·  Retour Quitter le guide"},
            {"Welcome to FireFrame", "Willkommen bei FireFrame", "Bienvenue dans FireFrame"},
            {"FireFrame replaces Amazon's home screen with a calm one. The next screens explain the main features and let you turn them on or leave them off. Every option, and more, is in Settings, top right. Once a day, the TV looks for updates of FireFrame and of your sideloaded apps. Nothing else leaves it unless you turn on the weather or a picture of the day.", "FireFrame ersetzt Amazons Startbildschirm durch einen ruhigen. Die nächsten Seiten erklären die wichtigsten Funktionen, und du schaltest sie ein oder lässt sie aus. Alle Optionen und mehr findest du in den Einstellungen oben rechts. Einmal am Tag sucht der Fernseher nach Updates für FireFrame und für Apps, die nicht aus dem Appstore sind. Sonst verlässt ihn nichts, solange du Wetter oder ein Bild des Tages nicht einschaltest.",
                    "FireFrame remplace l'écran d'accueil d'Amazon par un écran épuré. Les pages suivantes présentent les principales fonctions et vous laissent les activer ou non. Toutes les options, et d'autres encore, se trouvent dans les Paramètres, en haut à droite. Une fois par jour, le téléviseur cherche des mises à jour de FireFrame et de vos applis installées hors de l'Appstore. Rien d'autre ne le quitte, sauf si vous activez la météo ou une image du jour."},
            {"Set up", "Einrichten", "Configurer"},
            {"Skip", "Überspringen", "Passer"},
            {"The language of FireFrame's menus. Auto follows the TV. Default: Auto.", "Die Sprache der FireFrame-Menüs. Automatisch folgt dem Fernseher. Standard: Automatisch.",
                    "La langue des menus de FireFrame. Automatique suit le téléviseur. Par défaut\u00a0: Automatique."},
            {"12 or 24 hours. Auto follows the TV. Default: Auto.", "12 oder 24 Stunden. Automatisch folgt dem Fernseher. Standard: Automatisch.",
                    "12 ou 24 heures. Automatique suit le téléviseur. Par défaut\u00a0: Automatique."},
            {"Shows today's date under the clock. Default: Off.", "Zeigt das heutige Datum unter der Uhr. Standard: Aus.",
                    "Affiche la date du jour sous l'horloge. Par défaut\u00a0: Désactivé."},
            {"Shows the weather under the clock. It needs the internet: the coordinates of your city go to open-meteo.com, a free weather service, about every 30 minutes, which shows the TV's IP address to that service. Default: Off.", "Zeigt das Wetter unter der Uhr. Es braucht das Internet: Die Koordinaten deiner Stadt gehen etwa alle 30 Minuten an open-meteo.com, einen kostenlosen Wetterdienst, der dadurch die IP-Adresse des Fernsehers sieht. Standard: Aus.",
                    "Affiche la météo sous l'horloge. Internet est nécessaire\u00a0: les coordonnées de votre ville sont envoyées environ toutes les 30 minutes à open-meteo.com, un service météo gratuit, qui voit ainsi l'adresse IP du téléviseur. Par défaut\u00a0: Désactivé."},
            {"Choose a city…", "Stadt wählen…", "Choisir une ville…"},
            {"Next", "Weiter", "Suivant"},
            {"Where the wallpaper comes from. The built-in pictures work offline. Wikimedia or NASA picture of the day downloads one new picture a day (one request, up to 12 MB) and shows the TV's IP address to that site. Your own photos can be added from a computer later. Default: All.", "Woher der Hintergrund kommt. Die mitgelieferten Bilder funktionieren offline. Das Bild des Tages von Wikimedia oder NASA lädt einmal am Tag ein neues Bild (eine Anfrage, bis 12 MB) und zeigt dieser Seite die IP-Adresse des Fernsehers. Eigene Fotos kannst du später von einem Computer aus hinzufügen. Standard: Alle.",
                    "La provenance du fond d'écran. Les images intégrées fonctionnent hors ligne. L'image du jour Wikimedia ou NASA télécharge une nouvelle image par jour (une requête, 12 Mo maximum) et montre l'adresse IP du téléviseur à ce site. Vous pourrez ajouter vos propres photos plus tard depuis un ordinateur. Par défaut\u00a0: Toutes."},
            {"A warm, dark veil over FireFrame for the evening, with a moon button in the top row. Manual: you turn it on with the moon. Schedule: on from 22:00 to 6:00, which you can change in Settings. It uses almost no resources. Default: Off.", "Ein warmer, dunkler Schleier über FireFrame für den Abend, mit einem Mond-Knopf in der oberen Reihe. Manuell: du schaltest ihn mit dem Mond ein. Zeitplan: an von 22:00 bis 6:00, änderbar in den Einstellungen. Er braucht fast keine Ressourcen. Standard: Aus.",
                    "Un voile sombre et chaud sur FireFrame pour le soir, avec un bouton lune dans la rangée du haut. Manuel\u00a0: vous l'activez avec la lune. Programmé\u00a0: actif de 22:00 à 6:00, modifiable dans les Paramètres. Il ne consomme presque aucune ressource. Par défaut\u00a0: Désactivé."},
            {"Normal or compact app tiles. Compact shows more of the wallpaper. Default: Normal.", "Normale oder kompakte App-Kacheln. Kompakt zeigt mehr vom Hintergrund. Standard: Normal.",
                    "Tuiles d'applis normales ou compactes. Compacte laisse voir davantage le fond d'écran. Par défaut\u00a0: Normale."},
            {"App names", "App-Namen", "Noms des applis"},
            {"Shows the name under each app: always, only under the selected app, or never. Default: Always.", "Zeigt den Namen unter jeder App: immer, nur unter der ausgewählten App oder nie. Standard: Immer.",
                    "Affiche le nom sous chaque appli\u00a0: toujours, seulement sous l'appli sélectionnée, ou jamais. Par défaut\u00a0: Toujours."},
            {"A long press on Home opens FireFrame's own quick menu (Profiles, Apps, Sleep, Mirror display, Settings) instead of Amazon's. It is new: Amazon's menu may show for a moment before it. With it off, Amazon's menu stays as it is. Default: Off.", "Langes Drücken von Home öffnet FireFrames eigenes Schnellmenü (Profile, Apps, Ruhemodus, Display duplizieren, Einstellungen) statt Amazons Menü. Es ist neu: Amazons Menü kann kurz davor zu sehen sein. Ist es aus, bleibt Amazons Menü unverändert. Standard: Aus.",
                    "Un appui long sur Accueil ouvre le menu rapide de FireFrame (Profils, Applis, Veille, Recopie de l'écran, Paramètres) à la place de celui d'Amazon. C'est nouveau\u00a0: le menu d'Amazon peut apparaître un instant avant. Désactivé, le menu d'Amazon reste tel quel. Par défaut\u00a0: Désactivé."},
            {"Fewer Amazon ads and less tracking", "Weniger Amazon-Werbung und weniger Tracking", "Moins de pubs Amazon et moins de pistage"},
            {"Only a computer can switch off Amazon's built-in apps, so FireFrame can't do it here. On a computer in the same network, run:\n\nfiretv provision %s\n\nEverything can be undone with firetv restore.", "Nur ein Computer kann Amazons eingebaute Apps abschalten, deshalb kann FireFrame das hier nicht. Führe auf einem Computer im selben Netzwerk aus:\n\nfiretv provision %s\n\nMit firetv restore lässt sich alles rückgängig machen.",
                    "Seul un ordinateur peut désactiver les applis intégrées d'Amazon, donc FireFrame ne peut pas le faire ici. Sur un ordinateur du même réseau, lancez\u00a0:\n\nfiretv provision %s\n\nTout peut être annulé avec firetv restore."},
            {"Finish", "Fertig", "Terminer"},

            {"Folder", "Ordner", "Dossier"},
            {"Folder name", "Ordnername", "Nom du dossier"},
            {"Rename", "Umbenennen", "Renommer"},
            {"Delete folder", "Ordner löschen", "Supprimer le dossier"},
            {"Create folder", "Ordner erstellen", "Créer un dossier"},
            {"Add apps", "Apps hinzufügen", "Ajouter des applis"},
            {"Press OK on an app to add it to Home", "OK auf einer App drücken, um sie zu Home hinzuzufügen",
                    "Choisissez une appli avec OK pour l'ajouter à l'accueil"},
            {"Press OK on an app to put it in this folder", "OK auf einer App drücken, um sie in den Ordner zu legen",
                    "Choisissez une appli avec OK pour la mettre dans ce dossier"},
            {"Take out of folder", "Aus Ordner nehmen", "Sortir du dossier"},
            {"Added to %s", "Zu %s hinzugefügt", "Appli ajoutée à %s"},
            {"Hold OK or press Menu to take an app out of the folder", "OK gedrückt halten oder Menü drücken, um eine App aus dem Ordner zu nehmen",
                    "Maintenez OK ou appuyez sur Menu pour sortir une appli du dossier"},

            {"Hide app", "App ausblenden", "Masquer l'appli"},
            {"Hidden apps", "Ausgeblendete Apps", "Applis masquées"},
            {"Press OK on an app to show it again", "OK auf einer App drücken, um sie wieder einzublenden",
                    "Choisissez une appli avec OK pour l'afficher à nouveau"},
            {"Shown again", "Wieder eingeblendet", "Appli réaffichée"},
            {"App hidden", "App ausgeblendet", "Appli masquée"},
            {"No hidden apps", "Keine ausgeblendeten Apps", "Aucune appli masquée"},

            {"Clear", "Klar", "Dégagé"},
            {"Mostly clear", "Überwiegend klar", "Plutôt dégagé"},
            {"Partly cloudy", "Teilweise bewölkt", "Partiellement nuageux"},
            {"Cloudy", "Bewölkt", "Nuageux"},
            {"Fog", "Nebel", "Brouillard"},
            {"Drizzle", "Nieselregen", "Bruine"},
            {"Rain", "Regen", "Pluie"},
            {"Snow", "Schnee", "Neige"},
            {"Showers", "Schauer", "Averses"},
            {"Thunderstorm", "Gewitter", "Orage"},
        };
        for (String[] e : m) { DE.put(e[0], e[1]); FR.put(e[0], e[2]); }
        DE.putAll(AppUpdateTexts.DE); // App updates
        FR.putAll(AppUpdateTexts.FR); // App updates
        DE.putAll(PaymentHints.DE); // Payment hint
        FR.putAll(PaymentHints.FR); // Payment hint
        DE.putAll(UaWallpapers.DE); // Ukrainian wallpapers
        FR.putAll(UaWallpapers.FR); // Ukrainian wallpapers
    }

    // The language in use: "de", "fr", "uk" or "en". "auto" takes the TV's language when there is a table for it.
    static String code() {
        String l = "auto".equals(lang) ? tv().getLanguage() : lang;
        return "de".equals(l) || "fr".equals(l) || "uk".equals(l) ? l : "en";
    }

    static boolean german() {
        return "de".equals(code());
    }

    static boolean ukrainian() {
        return "uk".equals(code());
    }

    static String t(String en) {
        String c = code();
        String s = "de".equals(c) ? DE.get(en) : "fr".equals(c) ? FR.get(en) : "uk".equals(c) ? Uk.TEXTS.get(en) : null;
        return s != null ? s : en;
    }

    // For dates: the language picked in the settings, or the TV's own.
    static Locale locale() {
        String c = code();
        return "de".equals(c) ? Locale.GERMAN : "fr".equals(c) ? Locale.FRENCH : "uk".equals(c) ? new Locale("uk", "UA")
                : "en".equals(lang) ? Locale.ENGLISH : tv();
    }
}
