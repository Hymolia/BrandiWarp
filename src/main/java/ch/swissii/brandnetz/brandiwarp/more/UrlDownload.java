// 
// Decompiled by Procyon v0.5.36
// 

package ch.swissii.brandnetz.brandiwarp.more;

import ch.swissii.brandnetz.brandiwarp.BrandiWarp;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;

public class UrlDownload
{
    public UrlDownload(final String url, final BrandiWarp plugin, final String name) {
        try {
            final InputStream is = new URL(url).openStream();
            final File finaldest = new File(String.valueOf(plugin.getDataFolder().getAbsolutePath()) + "/" + name);
            finaldest.getParentFile().mkdir();
            finaldest.createNewFile();
            final OutputStream os = new FileOutputStream(finaldest);
            final byte[] data = new byte[1024];
            int count;
            while ((count = is.read(data, 0, 1024)) != -1) {
                os.write(data, 0, count);
            }
            os.flush();
            is.close();
            os.close();
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }
}
