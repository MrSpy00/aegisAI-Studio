using System;
using System.Diagnostics;
using System.IO;
using System.Runtime.InteropServices;
using System.Threading;
using System.Windows.Forms;

namespace AegisAI.Studio
{
    static class Program
    {
        [DllImport("shell32.dll", SetLastError = true)]
        private static extern void SetCurrentProcessExplicitAppUserModelID([MarshalAs(UnmanagedType.LPWStr)] string AppID);

        [DllImport("user32.dll", SetLastError = true)]
        private static extern IntPtr SendMessage(IntPtr hWnd, uint Msg, IntPtr wParam, IntPtr lParam);

        [DllImport("user32.dll", SetLastError = true)]
        private static extern IntPtr LoadImage(IntPtr hinst, string lpszName, uint uType, int cxDesired, int cyDesired, uint fuLoad);

        [DllImport("user32.dll", SetLastError = true)]
        private static extern bool SetWindowText(IntPtr hWnd, [MarshalAs(UnmanagedType.LPWStr)] string lpString);

        [DllImport("user32.dll", SetLastError = true)]
        private static extern int GetWindowLong(IntPtr hWnd, int nIndex);

        [DllImport("user32.dll", SetLastError = true)]
        private static extern int SetWindowLong(IntPtr hWnd, int nIndex, int dwNewLong);

        private delegate bool EnumWindowsProc(IntPtr hWnd, IntPtr lParam);

        [DllImport("user32.dll")]
        private static extern bool EnumWindows(EnumWindowsProc enumProc, IntPtr lParam);

        [DllImport("user32.dll")]
        private static extern uint GetWindowThreadProcessId(IntPtr hWnd, out uint lpdwProcessId);

        private const string APP_ID = "aegissoft.aegisai.studio";
        private const string WINDOW_TITLE = "aegisAI Studio — Kalıcı Persona Varlığı & Çoklu Beyin Çalışma İstasyonu";
        private const uint WM_SETICON = 0x0080;
        private const int GWL_EXSTYLE = -20;
        private const int WS_EX_APPWINDOW = 0x00040000;
        private const uint IMAGE_ICON = 1;
        private const uint LR_LOADFROMFILE = 0x00000010;
        private const uint LR_DEFAULTSIZE = 0x00000040;

        [STAThread]
        static void Main(string[] args)
        {
            try
            {
                SetCurrentProcessExplicitAppUserModelID(APP_ID);

                string baseDir = AppDomain.CurrentDomain.BaseDirectory;
                string targetJar = Path.Combine(baseDir, "target", "aegisai-studio-1.0.0-portable.jar");
                string rootJar = Path.Combine(baseDir, "aegisai-studio-1.0.0-portable.jar");
                string jarPath;
                if (File.Exists(targetJar) && File.Exists(rootJar))
                {
                    jarPath = File.GetLastWriteTimeUtc(targetJar) >= File.GetLastWriteTimeUtc(rootJar) ? targetJar : rootJar;
                }
                else
                {
                    jarPath = File.Exists(targetJar) ? targetJar : rootJar;
                }
                if (!File.Exists(jarPath))
                {
                    MessageBox.Show("Uygulama paketi (JAR) bulunamadı:\n" + jarPath + "\n\nÖnce aegisAI-Studio.bat --rebuild çalıştırın.", "aegisAI Studio", MessageBoxButtons.OK, MessageBoxIcon.Error);
                    return;
                }

                string iconPath = Path.Combine(baseDir, "assets", "logo", "aegis-kraken.ico");
                if (!File.Exists(iconPath))
                {
                    iconPath = Path.Combine(baseDir, "src", "main", "resources", "icons", "aegis-kraken.ico");
                }
                if (!File.Exists(iconPath))
                {
                    string userHome = Environment.GetFolderPath(Environment.SpecialFolder.UserProfile);
                    iconPath = Path.Combine(userHome, ".aegisai", "cache", "aegis-kraken.ico");
                }

                string javawPath = "javaw.exe";
                string javaHome = Environment.GetEnvironmentVariable("JAVA_HOME");
                if (!string.IsNullOrEmpty(javaHome))
                {
                    string candidate = Path.Combine(javaHome, "bin", "javaw.exe");
                    if (File.Exists(candidate))
                    {
                        javawPath = candidate;
                    }
                }

                ProcessStartInfo psi = new ProcessStartInfo();
                psi.FileName = javawPath;
                psi.Arguments = "-Dfile.encoding=UTF-8 -Dprism.lcdtext=false -Dprism.order=d3d,sw -jar \"" + jarPath + "\"";
                psi.WorkingDirectory = baseDir;
                psi.UseShellExecute = false;
                psi.CreateNoWindow = true;

                Process childProcess = Process.Start(psi);
                if (childProcess == null)
                {
                    MessageBox.Show("JVM başlatılamadı.", "aegisAI Studio", MessageBoxButtons.OK, MessageBoxIcon.Error);
                    return;
                }

                int targetPid = childProcess.Id;
                string targetIconPath = iconPath;

                Thread iconAttacher = new Thread(new ThreadStart(delegate
                {
                    try
                    {
                        IntPtr hIcon = IntPtr.Zero;
                        if (File.Exists(targetIconPath))
                        {
                            hIcon = LoadImage(IntPtr.Zero, targetIconPath, IMAGE_ICON, 0, 0, LR_LOADFROMFILE | LR_DEFAULTSIZE);
                        }

                        for (int attempt = 0; attempt < 50; attempt++)
                        {
                            Thread.Sleep(200);
                            if (childProcess.HasExited)
                            {
                                break;
                            }

                            IntPtr foundHwnd = IntPtr.Zero;
                            EnumWindows(delegate(IntPtr hWnd, IntPtr lParam)
                            {
                                uint pid;
                                GetWindowThreadProcessId(hWnd, out pid);
                                if (pid == (uint)targetPid)
                                {
                                    foundHwnd = hWnd;
                                    return false;
                                }
                                return true;
                            }, IntPtr.Zero);

                            if (foundHwnd != IntPtr.Zero)
                            {
                                SetWindowText(foundHwnd, WINDOW_TITLE);
                                if (hIcon != IntPtr.Zero)
                                {
                                    SendMessage(foundHwnd, WM_SETICON, (IntPtr)1, hIcon);
                                    SendMessage(foundHwnd, WM_SETICON, (IntPtr)0, hIcon);
                                }
                                int exStyle = GetWindowLong(foundHwnd, GWL_EXSTYLE);
                                if ((exStyle & WS_EX_APPWINDOW) == 0)
                                {
                                    SetWindowLong(foundHwnd, GWL_EXSTYLE, exStyle | WS_EX_APPWINDOW);
                                }
                                break;
                            }
                        }
                    }
                    catch
                    {
                    }
                }));
                iconAttacher.IsBackground = true;
                iconAttacher.Start();

                childProcess.WaitForExit();
            }
            catch (Exception ex)
            {
                MessageBox.Show("Başlatma hatası: " + ex.Message, "aegisAI Studio", MessageBoxButtons.OK, MessageBoxIcon.Error);
            }
        }
    }
}
