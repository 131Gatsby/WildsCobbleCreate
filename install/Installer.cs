// Windows .exe wrapper around Install-WildsCobbleCreate.ps1. The script is built
// into the program, so rebuild (build-exe.bat) after changing it.
using System;
using System.Diagnostics;
using System.IO;
using System.Reflection;

[assembly: AssemblyTitle("WildLands Cobble-Create installer")]
[assembly: AssemblyProduct("WildLands Cobble-Create")]
[assembly: AssemblyVersion("1.0.0.0")]

static class Installer
{
    static int Main()
    {
        Console.Title = "WildLands Cobble-Create installer";
        Console.WriteLine("Installing Prism Launcher and the WildLands Cobble-Create modpack...");

        int code = 1;
        string script = null;
        try
        {
            // A fresh name every run: a fixed name in Temp stays locked while another
            // installer window (or a virus scanner) still has the file open.
            script = Path.Combine(Path.GetTempPath(), "Install-WildsCobbleCreate-" + Guid.NewGuid().ToString("N") + ".ps1");
            using (Stream source = Assembly.GetExecutingAssembly().GetManifestResourceStream("install.ps1"))
            using (FileStream target = File.Create(script))
                source.CopyTo(target);

            var start = new ProcessStartInfo
            {
                FileName = Path.Combine(Environment.SystemDirectory, @"WindowsPowerShell\v1.0\powershell.exe"),
                Arguments = "-NoProfile -ExecutionPolicy Bypass -File \"" + script + "\"",
                UseShellExecute = false
            };
            using (Process process = Process.Start(start))
            {
                process.WaitForExit();
                code = process.ExitCode;
            }
        }
        catch (Exception error)
        {
            Console.WriteLine(error.Message);
        }
        finally
        {
            try { if (script != null) File.Delete(script); } catch { }
        }

        if (code != 0)
        {
            Console.WriteLine();
            Console.WriteLine("This computer did not let the installer run. You can install by hand instead:");
            Console.WriteLine("  1. Download and install Prism Launcher from https://prismlauncher.org/download/");
            Console.WriteLine("  2. In Prism choose \"Add Instance\", then \"Import\", and paste this link:");
            Console.WriteLine("     https://github.com/131Gatsby/WildsCobbleCreate/raw/main/WildsCobbleCreate-Prism.zip");
        }

        Console.WriteLine();
        Console.WriteLine("Press any key to close this window.");
        Console.ReadKey(true);
        return code;
    }
}
