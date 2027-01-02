package dev.crystal.client.gui;

import java.util.Map;
import java.util.stream.Collectors;

/**
 * What the menu shows for names that are English in the code. The names themselves stay
 * as they are: saved settings and profiles are stored under them.
 */
final class German {

    private static final Map<String, String> WORDS = """
            Eigene Items (englisch, mit Komma)=Eigene Items
            Text Color=Textfarbe
            Strength=Stärke
            Scale=Größe
            Opacity=Deckkraft
            Line Width=Liniendicke
            Background=Hintergrund
            Volume=Lautstärke
            Title Color=Titelfarbe
            Thickness=Dicke
            Color=Farbe
            Speed=Tempo
            Range=Reichweite
            Rainbow Speed=Regenbogen-Tempo
            Pitch=Tonhöhe
            Distance=Entfernung
            Delay (s)=Wartezeit (s)
            Brightness=Helligkeit
            Background Opacity=Deckkraft Hintergrund
            Write Delay (s)=Schreibpause (s)
            Width=Breite
            Weather=Wetter
            Wavy Cloth=Wellen im Stoff
            Wave Speed=Wellen-Tempo
            Wave Amount=Wellen-Stärke
            Warn Below %=Warnen unter %
            Voxel Size=Pixelgröße
            View=Ansicht
            Username=Spielername
            Toggle Sprint=Sprinten umschalten
            Toggle Sneak=Schleichen umschalten
            Toggle Instead Of Hold=Umschalten statt halten
            Timestamps=Uhrzeit
            Time=Tageszeit
            Team Color=Teamfarbe
            Switch Back=Danach zurückwechseln
            Subtitle Color=Untertitelfarbe
            Step (°)=Schritt (°)
            Stack Duplicates=Gleiche zusammenfassen
            Splash Potions=Wurftränke
            Sort Key=Taste: Sortieren
            Snap Key=Taste
            Smooth Zoom=Weicher Zoom
            Size=Größe
            Show Slot Count=Freie Plätze zeigen
            Show Sky Light=Himmelslicht zeigen
            Show Scores=Punkte zeigen
            Show Ping=Ping zeigen
            Show Percent=Prozent zeigen
            Show Own Nametag=Eigenen Namen zeigen
            Show Own=Eigene zeigen
            Show Logo=Logo zeigen
            Show Held Item=Item in der Hand zeigen
            Show Health=Leben zeigen
            Show FPS=FPS zeigen
            Show Degrees=Grad zeigen
            Show Clicks=Mausklicks zeigen
            Show Background=Hintergrund zeigen
            Show 1% Low=1%-Tief zeigen
            Sharpness On Every Hit=Schärfe-Partikel bei jedem Treffer
            Crits On Every Hit=Krit-Partikel bei jedem Treffer
            Shape=Form
            Shadow=Schatten
            Sensitivity=Empfindlichkeit
            Selection Color=Farbe der Auswahl
            Second Corner Color=Farbe der zweiten Ecke
            Scroll To Zoom=Mausrad zoomt
            Saturation=Sättigung
            Reset (s)=Zurücksetzen nach (s)
            Rainbow=Regenbogen
            Pressed Text=Text gedrückt
            Pressed Color=Farbe gedrückt
            Idle Text=Text sonst
            Idle Color=Farbe sonst
            Potions=Tränke
            Players Only=Nur Spieler
            Placeholder=Ersatzname
            Pixels=Pixel
            Only While Moving=Nur beim Laufen
            Only If Tool Helps=Nur wenn das Werkzeug hilft
            No Entity Shadows=Keine Schatten
            No Clouds=Keine Wolken
            No Biome Blend=Harte Biom-Übergänge
            Multiplier=Anzahl (×)
            Message=Nachricht
            Menu key=Menütaste
            Mention Sound=Ton bei deinem Namen
            Max View Distance=Höchste Sichtweite
            Max Simulation Distance=Höchste Simulationsweite
            Mark Enemies=Gegner markieren
            Lower Sensitivity=Maus langsamer
            Look=Aussehen
            Lingering Potions=Verweiltränke
            Layout=Anordnung
            Key Size=Tastengröße
            Intensity=Stärke
            Include Held Items=Item in der Hand auch
            Hue=Farbton
            Hotkey=Taste
            Horizontal Only=Nur waagerecht
            Hold Key=Taste zum Halten
            Hit Sound=Ton
            Highlight Your Name=Deinen Namen hervorheben
            Highlight Color=Farbe dafür
            Health Threshold=Ab wie viel Leben
            Freelook Key=Taste
            Font=Schriftart
            Fewer Particles=Weniger Partikel
            Factor=Vergrößerung
            FOV=Sichtfeld
            Enemy Color=Gegnerfarbe
            Durability=Haltbarkeit
            Dot Style=Als Punkt
            Disable Fog=Nebel aus
            Custom Text=Eigener Text
            Custom Color=Färben
            Copy Link to Clipboard=Link kopieren
            Contrast=Kontrast
            Column Width=Spaltenbreite
            Color Mode=Farbmodus
            Color By Durability=Farbe nach Haltbarkeit
            Chroma Text=Bunter Text
            Chroma=Regenbogen
            Blocked Keywords=Gesperrte Wörter
            Bars=Balken
            Bar Color=Balkenfarbe
            BG Style=Hintergrund-Stil
            BG Opacity=Deckkraft Hintergrund
            BG Color=Hintergrundfarbe
            Add Waypoint=Wegpunkt setzen
            API Key=API-Schlüssel
            Style=Stil
            Percent=Prozent
            Remaining=Übrig
            Off=Aus
            Vertical=Senkrecht
            Horizontal=Waagerecht
            Classic=Klassisch
            Clear=Klar
            Rain=Regen
            Thunder=Gewitter
            Day=Tag
            Night=Nacht
            Noon=Mittag
            Midnight=Mitternacht
            Sunrise=Sonnenaufgang
            Sunset=Sonnenuntergang
            Static=Fest
            Health=Leben
            Cross=Kreuz
            Custom=Eigenes
            Gap Cross=Kreuz mit Lücke
            Circle=Kreis
            Brackets=Klammern
            Anvil=Amboss
            Bow Hit=Bogentreffer
            Arrow Hit=Pfeiltreffer
            Experience=Erfahrung
            Knockback=Rückstoß
            Bell=Glocke
            Flat=Schlicht
            Glass=Glas
            Gradient=Verlauf
            Split=Farbstreifen
            Name Only=Nur Name
            Third Person Back=Von hinten
            Third Person Front=Von vorne
            First Person=Aus den Augen
            Smooth=Weich
            Player=Spieler
            Movement=Bewegung
            Render=Grafik
            Misc=Sonstiges
            """.lines().filter(l -> l.contains("=")).map(l -> l.split("=", 2)).collect(Collectors.toMap(p -> p[0], p -> p[1]));

    private German() {}

    static String of(String name) {
        return dev.crystal.client.util.Lang.german() ? WORDS.getOrDefault(name, name) : dev.crystal.client.util.Lang.t(name);
    }
}
