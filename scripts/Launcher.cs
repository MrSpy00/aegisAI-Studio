using System;
using System.Diagnostics;
using System.IO;
using System.Windows.Forms;

namespace AegisAI.Studio
{
    static class Program
    {
        [STAThread]
        static void Main(string[] args)
        {
            try
            {
                string baseDir = AppDomain.CurrentDomain.BaseDirectory;
                string jarPath = Path.Combine(baseDir, "target", "aegisai-studio-1.0.0-portable.jar");
                if (!File.Exists(jarPath))
                {
                    jarPath = Path.Combine(baseDir, "aegisai-studio-1.0.0-portable.jar");
                }
                if (!File.Exists(jarPath))
                {
                    MessageBox.Show("Uygulama paketi (JAR) bulunamadı:\n" + jarPath, "aegisAI Studio", MessageBoxButtons.OK, MessageBoxIcon.Error);
                    return;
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
                psi.Arguments = "-Dfile.encoding=UTF-8 -Dprism.lcdtext=false -jar \"" + jarPath + "\"";
                psi.WorkingDirectory = baseDir;
                psi.UseShellExecute = false;
                psi.CreateNoWindow = true;

                Process.Start(psi);
            }
            catch (Exception ex)
            {
                MessageBox.Show("Başlatma hatası: " + ex.Message, "aegisAI Studio", MessageBoxButtons.OK, MessageBoxIcon.Error);
            }
        }
    }
}
