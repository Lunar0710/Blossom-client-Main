// The window around the real installer (electron-builder's NSIS one), which still does the work: files, shortcuts,
// uninstaller. It is loaded from our server while installing, so this program stays small; the checksum in "info"
// says whether it is the right one. Updates from inside the launcher use that installer directly.
// Built by scripts/make-setup.cjs with the C# 5 compiler every Windows has.
using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Linq;
using System.Net;
using System.Reflection;
using System.Threading;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Markup;
using System.Windows.Media;
using System.Windows.Media.Animation;
using System.Windows.Shapes;
using Microsoft.Win32;
using Path = System.IO.Path;

static class Setup
{
    static Window win;
    static string product, version, guid, folder, server, sha256;
    static long total, load;
    static bool working, failed;
    static volatile bool quit;
    static Thread work;
    static readonly bool german = System.Globalization.CultureInfo.CurrentUICulture.TwoLetterISOLanguageName == "de";
    static double shown, target;
    static TimeSpan last;
    static readonly List<Shape> petals = new List<Shape>();
    static readonly RotateTransform turn = new RotateTransform();
    static readonly ScaleTransform grow = new ScaleTransform(1, 1);

    static T Get<T>(string name) where T : class { return (T)win.FindName(name); }
    static string T(string de, string en) { return german ? de : en; }
    static Stream Res(string name) { return Assembly.GetExecutingAssembly().GetManifestResourceStream(name); }

    [STAThread]
    static void Main()
    {
        bool first;
        using (new Mutex(true, "BlossomSetup", out first))
        {
            if (!first) return;
            var temp = Path.Combine(Path.GetTempPath(), "BlossomSetup-" + Guid.NewGuid().ToString("N"));
            Directory.CreateDirectory(temp);
            try { Run(temp); }
            finally { quit = true; if (work != null) work.Join(3000); try { Directory.Delete(temp, true); } catch (Exception) { } }
        }
    }

    static void Run(string temp)
    {
        using (var r = new StreamReader(Res("info"))) { product = r.ReadLine(); version = r.ReadLine(); total = long.Parse(r.ReadLine()); guid = r.ReadLine(); server = r.ReadLine(); sha256 = r.ReadLine(); load = long.Parse(r.ReadLine()); }
        foreach (var f in new[] { "geist-medium.ttf", "geist-semibold.ttf" })
            using (var s = Res(f)) using (var o = File.Create(Path.Combine(temp, f))) s.CopyTo(o);

        var app = new Application { ShutdownMode = ShutdownMode.OnMainWindowClose };
        using (var s = Res("xaml")) win = (Window)XamlReader.Load(s);
        win.FontFamily = new FontFamily(new Uri(temp + "\\"), "./#Geist Medium, ./#Geist, Segoe UI");
        using (var s = Res("icon")) win.Icon = System.Windows.Media.Imaging.BitmapFrame.Create(s, System.Windows.Media.Imaging.BitmapCreateOptions.None, System.Windows.Media.Imaging.BitmapCacheOption.OnLoad);

        Words();
        string old = null, at = null;
        FindInstalled(ref old, ref at);
        folder = at ?? Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "Programs", product);
        Get<TextBlock>("Title").Text = old == null ? T("Blossom installieren", "Install Blossom") : old == version ? T("Blossom ist schon da", "Blossom is already here") : T("Blossom aktualisieren", "Update Blossom");
        Get<TextBlock>("Sub").Text = old == null ? "Version " + version : old == version ? T("Version " + version + " kann neu installiert werden. Deine Einstellungen bleiben.", "Version " + version + " can be installed again. Your settings stay.") : T("Von Version " + old + " auf " + version + ". Deine Einstellungen bleiben.", "From version " + old + " to " + version + ". Your settings stay.");
        Get<Button>("Go").Content = old == null ? T("Installieren", "Install") : old == version ? T("Neu installieren", "Install again") : T("Aktualisieren", "Update");
        Get<TextBlock>("Folder").Text = folder;

        Draw();
        Get<Border>("Bar").MouseLeftButtonDown += delegate { win.DragMove(); };
        Get<Button>("Min").Click += delegate { win.WindowState = WindowState.Minimized; };
        Get<Button>("Close").Click += delegate { win.Close(); };
        win.Closing += (s, e) => { if (working) e.Cancel = true; };
        Get<Button>("Change").Click += delegate { Change(); };
        Get<Button>("Go").Click += delegate { Start(temp); };
        Get<Button>("End").Click += delegate
        {
            if (failed) { Show("PStart"); Petals(1); return; }
            if (Get<CheckBox>("Launch").IsChecked == true)
                Process.Start(new ProcessStartInfo(Path.Combine(folder, product + ".exe")) { WorkingDirectory = folder });
            win.Close();
        };
        app.Run(win);
    }

    static void Words()
    {
        Get<TextBlock>("FolderName").Text = T("Ordner", "Folder");
        Get<Button>("Change").Content = T("Ändern", "Change");
        Get<CheckBox>("Desktop").Content = T("Verknüpfung auf dem Desktop", "Shortcut on the desktop");
        Get<CheckBox>("Launch").Content = T("Blossom gleich starten", "Start Blossom now");
        System.Windows.Automation.AutomationProperties.SetName(Get<Button>("Min"), T("Minimieren", "Minimize"));
        System.Windows.Automation.AutomationProperties.SetName(Get<Button>("Close"), T("Schließen", "Close"));
    }

    static void FindInstalled(ref string old, ref string at)
    {
        using (var k = Registry.CurrentUser.OpenSubKey(@"Software\Microsoft\Windows\CurrentVersion\Uninstall"))
        {
            if (k == null) return;
            foreach (var n in k.GetSubKeyNames())
                using (var e = k.OpenSubKey(n))
                {
                    var name = e.GetValue("DisplayName") as string;
                    var icon = e.GetValue("DisplayIcon") as string;
                    if (name == null || icon == null || !name.StartsWith(product + " ")) continue;
                    var dir = Path.GetDirectoryName(icon.Split(',')[0].Trim('"'));
                    if (!Directory.Exists(dir)) continue;
                    old = e.GetValue("DisplayVersion") as string ?? name.Substring(product.Length + 1);
                    at = dir;
                }
        }
    }

    static void Change()
    {
        using (var d = new System.Windows.Forms.FolderBrowserDialog { Description = T("Wohin soll Blossom?", "Where should Blossom go?"), SelectedPath = folder })
        {
            if (d.ShowDialog() != System.Windows.Forms.DialogResult.OK) return;
            // Always a folder of its own: the uninstaller removes the whole folder.
            folder = string.Equals(Path.GetFileName(d.SelectedPath), product, StringComparison.OrdinalIgnoreCase) ? d.SelectedPath : Path.Combine(d.SelectedPath, product);
            Get<TextBlock>("Folder").Text = folder;
            Hint(null);
        }
    }

    static void Hint(string text)
    {
        var h = Get<TextBlock>("Hint");
        h.Text = text ?? "";
        h.Visibility = text == null ? Visibility.Collapsed : Visibility.Visible;
    }

    static void Show(string page)
    {
        foreach (var p in new[] { "PStart", "PWork", "PDone" })
            Get<FrameworkElement>(p).Visibility = p == page ? Visibility.Visible : Visibility.Collapsed;
        var show = Get<FrameworkElement>(page);
        if (SystemParameters.ClientAreaAnimation) show.BeginAnimation(UIElement.OpacityProperty, new DoubleAnimation(0, 1, TimeSpan.FromMilliseconds(260)));
    }

    static void Start(string temp)
    {
        try
        {
            // Unpacked once in the temp folder, then copied over.
            foreach (var root in new[] { Path.GetPathRoot(folder), Path.GetPathRoot(temp) }.Distinct())
                if (new DriveInfo(root).AvailableFreeSpace < total * 2) { var gb = Math.Ceiling(total * 2 / 1e9 * 10) / 10; Hint(T("Auf " + root + " ist zu wenig Platz. Blossom braucht dort " + gb + " GB.", "There is too little space on " + root + ". Blossom needs " + gb + " GB there.")); return; }
        }
        catch (Exception) { Hint(T("Dieser Ordner geht nicht. Nimm bitte einen anderen.", "This folder does not work. Please pick another one.")); return; }
        Hint(null);
        failed = false; shown = target = 0; last = TimeSpan.Zero;
        Petals(0);
        Show("PWork");
        CompositionTarget.Rendering += Count;
        var desktop = Get<CheckBox>("Desktop").IsChecked == true;
        work = new Thread(() =>
        {
            string error = null;
            try { Install(temp, desktop); } catch (Exception e) { error = e.Message; }
            if (quit) return;
            win.Dispatcher.Invoke(new Action(() => Done(error)));
        }) { IsBackground = true };
        work.Start();
    }

    static void Install(string temp, bool desktop)
    {
        var exe = Path.Combine(temp, "installer.exe");
        Download(exe);
        // From here on closing the window would leave half an installation.
        win.Dispatcher.Invoke(new Action(() => { working = true; Get<Button>("Close").IsEnabled = false; }));
        var began = DateTime.Now.AddSeconds(-2);
        // Without a known folder the installer asks Windows for one and reads past the end of the answer, which
        // crashes it now and then (electron-builder's multiUser.nsh). So it is told before a first install.
        using (var k = Registry.CurrentUser.CreateSubKey(@"Software\" + guid))
            if (k.GetValue("InstallLocation") == null) k.SetValue("InstallLocation", folder);
        // Quoted: it reads the option itself and would stop at the first space.
        using (var p = Process.Start(new ProcessStartInfo(exe, "/S /currentuser" + (desktop ? "" : " --no-desktop-shortcut") + " \"/D=" + folder + "\"") { UseShellExecute = false }))
        {
            var phase = 0;
            while (!p.WaitForExit(200))
            {
                long unpacked = 0;
                foreach (var d in Directory.GetDirectories(Path.GetTempPath(), "ns*.tmp"))
                    if (Directory.GetCreationTime(d) > began) unpacked += Size(Path.Combine(d, "7z-out"));
                if (phase == 0 && unpacked > 0) phase = 1;
                if (phase == 1 && unpacked >= total * .98) phase = 2;
                if (phase == 1) Report(.6 + .2 * unpacked / total, T("Dateien werden entpackt", "Unpacking the files"));
                // An update deletes the old files first, so only now the folder says how far it is.
                else if (phase == 2) Report(.8 + .18 * Math.Min(1, (double)Size(folder) / total), T("Dateien werden kopiert", "Copying the files"));
                else Report(.6, T("Installer startet", "Starting the installer"));
            }
            if (p.ExitCode != 0) throw new Exception(T("Der Installer hat mit Fehler " + p.ExitCode + " abgebrochen.", "The installer stopped with error " + p.ExitCode + "."));
        }
        if (!File.Exists(Path.Combine(folder, product + ".exe"))) throw new Exception(T("Blossom ist nicht im Ordner angekommen. Vielleicht hat der Virenschutz es aufgehalten.", "Blossom did not arrive in the folder. Maybe the virus scanner stopped it."));
        Report(1, T("Gleich fertig", "Almost done"));
        while (true) { var there = false; win.Dispatcher.Invoke(new Action(() => there = shown >= 1)); if (there) break; Thread.Sleep(50); }
        Thread.Sleep(350);
    }

    // In the parts the server keeps it in: a part that breaks off is loaded again, the ones before it stay.
    static void Download(string exe)
    {
        ServicePointManager.SecurityProtocol = (SecurityProtocolType)3072; // TLS 1.2, which older .NET does not use by itself
        Report(0, T("Blossom wird heruntergeladen", "Downloading Blossom"));
        using (var o = new FileStream(exe, FileMode.Create, FileAccess.ReadWrite))
        {
            var buf = new byte[1 << 16];
            for (var part = 0; o.Position < load; part++)
            {
                var start = o.Position;
                for (var tries = 1; ; tries++)
                {
                    try
                    {
                        var ask = (HttpWebRequest)WebRequest.Create(server + "/get/" + sha256 + "/" + part);
                        ask.UserAgent = "Blossom-Setup"; ask.Timeout = ask.ReadWriteTimeout = 30000;
                        using (var answer = ask.GetResponse()) using (var s = answer.GetResponseStream())
                        {
                            int n; long mb = -1;
                            while ((n = s.Read(buf, 0, buf.Length)) > 0)
                            {
                                if (quit) throw new OperationCanceledException();
                                o.Write(buf, 0, n);
                                if (o.Position >> 20 == mb) continue;
                                mb = o.Position >> 20;
                                Report(.6 * o.Position / load, T(mb + " von " + (load >> 20) + " MB heruntergeladen", mb + " of " + (load >> 20) + " MB downloaded"));
                            }
                            if (o.Position == start || answer.ContentLength >= 0 && o.Position - start != answer.ContentLength) throw new IOException();
                        }
                        break;
                    }
                    catch (Exception e)
                    {
                        if (quit) throw;
                        var web = e as WebException; var said = web == null ? null : web.Response as HttpWebResponse;
                        if (said != null && said.StatusCode == HttpStatusCode.Gone)
                            throw new Exception(T("Dieser Installer ist veraltet. Lade ihn dir bitte neu herunter.", "This installer is out of date. Please download it again."));
                        if (tries == 5) throw new Exception(T("Der Download ist abgebrochen. Prüf bitte dein Internet.", "The download broke off. Please check your internet."));
                        o.Position = start; o.SetLength(start);
                        Thread.Sleep(tries * 1000);
                    }
                }
            }
            o.Position = 0;
            using (var h = System.Security.Cryptography.SHA256.Create())
                if (o.Length != load || BitConverter.ToString(h.ComputeHash(o)).Replace("-", "").ToLowerInvariant() != sha256)
                    throw new Exception(T("Der Download ist beschädigt. Versuch es bitte noch mal.", "The download is damaged. Please try again."));
        }
    }

    static long Size(string dir)
    {
        try { return new DirectoryInfo(dir).EnumerateFiles("*", SearchOption.AllDirectories).Sum(f => f.Length); }
        catch (Exception) { return 0; } // gone or still being written: the next look counts it
    }

    static void Report(double part, string step)
    {
        win.Dispatcher.BeginInvoke(new Action(() =>
        {
            target = Math.Max(target, Math.Min(1, part));
            if (step != null) Get<TextBlock>("Step").Text = step;
        }));
    }

    // The real progress comes in jumps. The number runs after it at a steady pace, and creeps on a little while it waits.
    static void Count(object sender, EventArgs e)
    {
        var now = ((RenderingEventArgs)e).RenderingTime;
        var dt = last == TimeSpan.Zero ? 0 : Math.Min(.1, (now - last).TotalSeconds);
        last = now;
        var behind = target - shown;
        if (behind > 0) shown = Math.Min(target, shown + dt * Math.Min(.28, .05 + behind * 1.2));
        else if (target < 1) shown = Math.Min(Math.Min(.99, target + .08), shown + dt * .012);
        Get<TextBlock>("Percent").Text = Math.Floor(shown * 100) + " %";
        Petals(shown);
    }

    static void Done(string error)
    {
        working = false; failed = error != null;
        CompositionTarget.Rendering -= Count;
        Get<Button>("Close").IsEnabled = true;
        Get<TextBlock>("DoneTitle").Text = failed ? T("Das hat nicht geklappt", "That did not work") : T("Blossom ist startklar", "Blossom is ready");
        Get<TextBlock>("DoneSub").Text = failed ? error : T("Version " + version + " ist installiert.", "Version " + version + " is installed.");
        Get<CheckBox>("Launch").Visibility = failed ? Visibility.Collapsed : Visibility.Visible;
        Get<Button>("End").Content = failed ? T("Noch mal versuchen", "Try again") : T("Fertig", "Done");
        Show("PDone");
        if (!failed && SystemParameters.ClientAreaAnimation)
        {
            var ease = new BackEase { Amplitude = .5, EasingMode = EasingMode.EaseOut };
            var time = TimeSpan.FromMilliseconds(900);
            var a = new DoubleAnimation(.82, 1, time) { EasingFunction = ease };
            grow.BeginAnimation(ScaleTransform.ScaleXProperty, a);
            grow.BeginAnimation(ScaleTransform.ScaleYProperty, a);
        }
    }

    // ---- the flower: its petals are the progress

    static Path_ Petal(double angle, Brush fill)
    {
        var t = new TransformGroup();
        t.Children.Add(new ScaleTransform(.93, .95));
        t.Children.Add(new TranslateTransform(0, -4));
        t.Children.Add(new RotateTransform(angle));
        return new Path_ { Data = (Geometry)win.FindResource("Petal"), Fill = fill, RenderTransform = t };
    }

    static void Draw()
    {
        var flower = Get<Canvas>("Flower");
        var both = new TransformGroup();
        both.Children.Add(grow); both.Children.Add(turn);
        flower.RenderTransform = both;
        var pink = (Brush)win.FindResource("Pink");
        for (var i = 0; i < 5; i++) { var ghost = Petal(i * 72, pink); ghost.Opacity = .16; flower.Children.Add(ghost); }
        for (var i = 0; i < 5; i++) { var p = Petal(i * 72, pink); petals.Add(p); flower.Children.Add(p); }
        var middle = new Ellipse { Width = 13, Height = 13, Fill = pink };
        Canvas.SetLeft(middle, -6.5); Canvas.SetTop(middle, -6.5);
        flower.Children.Add(middle);
        if (!SystemParameters.ClientAreaAnimation) return;

        turn.BeginAnimation(RotateTransform.AngleProperty, new DoubleAnimation(-4, 4, TimeSpan.FromSeconds(5)) { AutoReverse = true, RepeatBehavior = RepeatBehavior.Forever, EasingFunction = new SineEase { EasingMode = EasingMode.EaseInOut } });
        // A few loose petals drift down behind it.
        var fall = Get<Canvas>("Fall");
        var rnd = new Random(7);
        for (var i = 0; i < 9; i++)
        {
            var size = .16 + rnd.NextDouble() * .16;
            var move = new TranslateTransform(); var spin = new RotateTransform();
            var t = new TransformGroup();
            t.Children.Add(new TranslateTransform(0, 26)); t.Children.Add(new ScaleTransform(size, size)); t.Children.Add(spin); t.Children.Add(move);
            fall.Children.Add(new Path_ { Data = (Geometry)win.FindResource("Petal"), Fill = pink, Opacity = .25 + rnd.NextDouble() * .3, RenderTransform = t });
            var x = 440 + rnd.NextDouble() * 330; var time = TimeSpan.FromSeconds(9 + rnd.NextDouble() * 8); var from = TimeSpan.FromSeconds(-rnd.NextDouble() * 17);
            move.BeginAnimation(TranslateTransform.YProperty, new DoubleAnimation(-20, 505, time) { BeginTime = from, RepeatBehavior = RepeatBehavior.Forever });
            move.BeginAnimation(TranslateTransform.XProperty, new DoubleAnimation(x, x - 90, time) { BeginTime = from, RepeatBehavior = RepeatBehavior.Forever });
            spin.BeginAnimation(RotateTransform.AngleProperty, new DoubleAnimation(0, 360, time) { BeginTime = from, RepeatBehavior = RepeatBehavior.Forever });
        }
    }

    static void Petals(double part)
    {
        for (var i = 0; i < petals.Count; i++) petals[i].Opacity = Math.Max(0, Math.Min(1, part * 5 - i));
    }
}

/// System.Windows.Shapes.Path under a name that does not clash with System.IO.Path.
class Path_ : Shape
{
    public Geometry Data;
    protected override Geometry DefiningGeometry { get { return Data; } }
}
