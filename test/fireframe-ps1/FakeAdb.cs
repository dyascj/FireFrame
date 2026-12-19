using System;
using System.IO;

// Stands in for adb in tests.ps1. It writes every call down, keeps what is pushed, and fails where
// the test asks it to. Compiled by Windows PowerShell 5.1, so this is C# 5.
//
//   FAKE_ADB       the folder for calls.txt (time, tab, arguments) and for the pushed files
//   FAKE_STATES    what get-state says, one answer per call, the last one for good: "unauthorized device"
//   FAKE_CONNECT   how many seconds "connect" takes. The real one takes about 20 when nothing answers.
//   FAKE_FAIL      a call that contains this text fails
//   FAKE_PACKAGES  what "pm list packages" prints
//   FAKE_START     what "am start" prints. Like the real one, it can print an error and still exit with 0.
static class FakeAdb
{
    static int Main(string[] args)
    {
        string dir = Environment.GetEnvironmentVariable("FAKE_ADB");
        string call = string.Join(" ", args);
        File.AppendAllText(Path.Combine(dir, "calls.txt"), DateTime.UtcNow.Ticks + "\t" + call + "\n");

        string fail = Setting("FAKE_FAIL", "");
        if (fail != "" && call.Contains(fail))
        {
            Console.Error.WriteLine("adb: error: fake failure");
            return 1;
        }
        if (call.EndsWith(" get-state"))
        {
            string[] states = Setting("FAKE_STATES", "device").Split(' ');
            string counter = Path.Combine(dir, "states.txt");
            int n = File.Exists(counter) ? int.Parse(File.ReadAllText(counter)) : 0;
            File.WriteAllText(counter, (n + 1).ToString());
            string state = states[Math.Min(n, states.Length - 1)];
            if (state != "device")
            {
                Console.Error.WriteLine("error: device " + state);
                return 1;
            }
            Console.WriteLine(state);
        }
        // The real adb exits with 0 even when it couldn't connect.
        else if (args[0] == "connect")
        {
            System.Threading.Thread.Sleep(int.Parse(Setting("FAKE_CONNECT", "0")) * 1000);
            Console.WriteLine("failed to authenticate to " + args[1]);
        }
        else if (call.Contains("pm list packages")) Console.WriteLine(Setting("FAKE_PACKAGES", "package:ua.ukrsofttech.fireframe"));
        else if (call.Contains("am start")) Console.WriteLine(Setting("FAKE_START", "Status: ok"));
        else if (args.Length == 5 && args[2] == "push")
        {
            File.Copy(args[3], Path.Combine(dir, Path.GetFileName(args[4])), true);
            Console.Error.WriteLine("1 file pushed, 0 skipped."); // on stderr, as some versions of adb do
        }
        return 0;
    }

    static string Setting(string name, string otherwise)
    {
        string value = Environment.GetEnvironmentVariable(name);
        return string.IsNullOrEmpty(value) ? otherwise : value;
    }
}
