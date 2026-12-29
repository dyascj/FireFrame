package com.fireframe.home;

import java.util.HashMap;
import java.util.Map;

// The German and French texts of the app updates. They are here and not in L, so that taking over a later FireFrame stays
// easy. The Ukrainian ones are in Uk.
final class AppUpdateTexts {
    private AppUpdateTexts() {}

    static final Map<String, String> DE = new HashMap<>(), FR = new HashMap<>();
    static {
        DE.put("Update to %s", "Auf %s aktualisieren");
        DE.put("%s is out. Update it from Settings, top right.", "%s ist da. Aktualisiere es in den Einstellungen oben rechts.");
        DE.put("After the download, open the file with APKMirror Installer, from the list of apps.", "Öffne die Datei nach dem Download mit APKMirror Installer aus der App-Liste.");
        DE.put("After the installation, choose Done in Downloader.", "Wähle nach der Installation Done in Downloader.");
        DE.put("Install Downloader first. It opens the download pages.", "Installiere zuerst Downloader. Damit öffnen sich die Download-Seiten.");
        DE.put("Install APKMirror Installer first. It installs the downloaded file.", "Installiere zuerst APKMirror Installer. Damit wird die geladene Datei installiert.");
        // One-step installs
        DE.put("Looking for the apps…", "Apps werden gesucht…");
        DE.put("Preparing…", "Wird vorbereitet…");
        DE.put("Download", "Herunterladen");
        DE.put("Checking the file…", "Datei wird geprüft…");
        DE.put("Installed", "Installiert");
        DE.put("Use Downloader", "Downloader verwenden");
        DE.put("Install", "Installieren");
        DE.put("from APKMirror", "von APKMirror");
        DE.put("from its developers", "von den Entwicklern");
        DE.put("%s MB", "%s MB");
        DE.put("%s / %s MB", "%s / %s MB");
        DE.put("APKMirror's page didn't open.", "Die Seite von APKMirror ging nicht auf.");
        DE.put("APKMirror didn't start the download.", "APKMirror hat den Download nicht gestartet.");
        DE.put("APKMirror doesn't have it.", "APKMirror hat es nicht.");
        DE.put("Couldn't reach APKMirror.", "APKMirror war nicht erreichbar.");
        DE.put("The download broke off.", "Der Download brach ab.");
        DE.put("Not enough space on the TV.", "Nicht genug Platz auf dem Fernseher.");
        DE.put("The file isn't the one APKMirror lists.", "Die Datei ist nicht die, die APKMirror angibt.");
        DE.put("The file isn't the one FireFrame expects.", "Die Datei ist nicht die, die FireFrame erwartet.");
        DE.put("The app is signed by someone else than the installed one.", "Die App ist von jemand anderem signiert als die installierte.");
        DE.put("FireFrame can't check who signed the app.", "FireFrame kann nicht prüfen, wer die App signiert hat.");
        DE.put("Android can't read this bundle.", "Android kann dieses Paket nicht lesen.");
        DE.put("Android didn't install it: %s", "Android hat es nicht installiert: %s");
        DE.put("App installs", "App-Installation");
        DE.put("Built-in only", "Nur eingebaut");
        DE.put("Downloader", "Downloader");
        DE.put("Aurora Store", "Aurora Store");
        DE.put("Open in Downloader", "In Downloader öffnen");
        DE.put("Open in Aurora Store", "In Aurora Store öffnen");
        // Ukrainian apps in the setup guide
        DE.put("Kyivstar TV", "Kyivstar TV");
        DE.put("Ukrainian apps", "Ukrainische Apps");
        DE.put("Uncheck the ones you don't want, then press Next. Each one is installed after your OK on the TV.", "Entferne den Haken bei denen, die du nicht willst, und drücke dann Weiter. Jede wird erst nach deinem OK am Fernseher installiert.");
        DE.put("OK Check or uncheck  ·  Back Leave the guide", "OK Haken setzen oder entfernen  ·  Zurück Assistent verlassen");
        DE.put("FireFrame installs apps through Aurora Store, so it comes first.", "FireFrame installiert Apps über Aurora Store, deshalb kommt es zuerst.");
        FR.put("Update to %s", "Mettre à jour vers %s");
        FR.put("%s is out. Update it from Settings, top right.", "%s est disponible. Mettez-le à jour dans les Paramètres, en haut à droite.");
        FR.put("After the download, open the file with APKMirror Installer, from the list of apps.", "Après le téléchargement, ouvrez le fichier avec APKMirror Installer, depuis la liste des applis.");
        FR.put("After the installation, choose Done in Downloader.", "Après l'installation, choisissez Done dans Downloader.");
        FR.put("Install Downloader first. It opens the download pages.", "Installez d'abord Downloader. Il ouvre les pages de téléchargement.");
        FR.put("Install APKMirror Installer first. It installs the downloaded file.", "Installez d'abord APKMirror Installer. Il installe le fichier téléchargé.");
        FR.put("Looking for the apps…", "Recherche des applis…");
        FR.put("Preparing…", "Préparation…");
        FR.put("Download", "Télécharger");
        FR.put("Checking the file…", "Vérification du fichier…");
        FR.put("Installed", "Installée");
        FR.put("Use Downloader", "Utiliser Downloader");
        FR.put("Install", "Installer");
        FR.put("from APKMirror", "depuis APKMirror");
        FR.put("from its developers", "depuis ses développeurs");
        FR.put("%s MB", "%s Mo");
        FR.put("%s / %s MB", "%s / %s Mo");
        FR.put("APKMirror's page didn't open.", "La page d'APKMirror ne s'est pas ouverte.");
        FR.put("APKMirror didn't start the download.", "APKMirror n'a pas lancé le téléchargement.");
        FR.put("APKMirror doesn't have it.", "APKMirror ne l'a pas.");
        FR.put("Couldn't reach APKMirror.", "Impossible de joindre APKMirror.");
        FR.put("The download broke off.", "Le téléchargement s'est interrompu.");
        FR.put("Not enough space on the TV.", "Pas assez d'espace sur le téléviseur.");
        FR.put("The file isn't the one APKMirror lists.", "Le fichier n'est pas celui qu'indique APKMirror.");
        FR.put("The file isn't the one FireFrame expects.", "Le fichier n'est pas celui qu'attend FireFrame.");
        FR.put("The app is signed by someone else than the installed one.", "L'appli n'est pas signée par le même auteur que celle installée.");
        FR.put("FireFrame can't check who signed the app.", "FireFrame ne peut pas vérifier qui a signé l'appli.");
        FR.put("Android can't read this bundle.", "Android ne peut pas lire ce paquet.");
        FR.put("Android didn't install it: %s", "Android ne l'a pas installée\u00a0: %s");
        FR.put("App installs", "Installation des applis");
        FR.put("Built-in only", "Intégrée uniquement");
        FR.put("Downloader", "Downloader");
        FR.put("Aurora Store", "Aurora Store");
        FR.put("Open in Downloader", "Ouvrir dans Downloader");
        FR.put("Open in Aurora Store", "Ouvrir dans Aurora Store");
        FR.put("Kyivstar TV", "Kyivstar TV");
        FR.put("Ukrainian apps", "Applis ukrainiennes");
        FR.put("Uncheck the ones you don't want, then press Next. Each one is installed after your OK on the TV.", "Décochez celles que vous ne voulez pas, puis appuyez sur Suivant. Chacune est installée après votre OK sur le téléviseur.");
        FR.put("OK Check or uncheck  ·  Back Leave the guide", "OK Cocher ou décocher  ·  Retour Quitter le guide");
        FR.put("FireFrame installs apps through Aurora Store, so it comes first.", "FireFrame installe les applis avec Aurora Store, il vient donc en premier.");
    }
}
