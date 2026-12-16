package com.certificatemintra.app;
import android.graphics.Bitmap;
import org.junit.Test; import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner; import org.robolectric.annotation.GraphicsMode; import org.robolectric.annotation.Config;
import java.io.*;
@RunWith(RobolectricTestRunner.class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk=34)
public class TemplateShotTest {
  @Test public void shoot() throws Exception {
    CertData d = new CertData("Institute of Excellence","Certificate of Achievement","Aarav Sharma","Advanced Python Programming","Completed with Distinction","This certificate is proudly presented in recognition of outstanding dedication, successful completion of the program, and exemplary performance throughout the course.","16 December 2026","CM-2026-001","Dr. Priya Sen","Director","","");
    for (int i=0;i<Templates.INSTANCE.getAll().size();i++){
      String[] badges={"gold","navy","emerald","red","gold","gold","gold","purple"};
      Bitmap badge = android.graphics.BitmapFactory.decodeFile("/home/hatch/workspace/certificatemintra-app/native/assets/badge-"+badges[i]+".png");
      Bitmap b = CertRenderer.INSTANCE.render(d, Templates.INSTANCE.getAll().get(i), null, null, null, 0, null, 1754, 1240, badge);
      File f = new File("/home/hatch/workspace/certificatemintra-app/qa/templates/template-"+(i+1)+"-"+Templates.INSTANCE.getAll().get(i).getName().replace(' ','-')+".png");
      try(FileOutputStream o=new FileOutputStream(f)){ b.compress(Bitmap.CompressFormat.PNG,100,o); }
      System.out.println(f.getName()+" "+f.length());
    }
    // batch parser test
    java.io.File x = new java.io.File("/home/hatch/workspace/certificatemintra-app/native/assets/CertificateMitra-demo-batch.xlsx");
    java.util.List<java.util.Map<String,String>> rows = BatchParser.INSTANCE.parse(new FileInputStream(x), x.getName());
    System.out.println("xlsx rows="+rows.size()+" first="+rows.get(0));
    if(rows.size()!=3 || !"Aarav Sharma".equals(rows.get(0).get("name"))) throw new AssertionError("xlsx parse failed");
    java.io.File csv = new java.io.File("/home/hatch/workspace/certificatemintra-app/native/assets/CertificateMitra-demo-batch.csv");
    rows = BatchParser.INSTANCE.parse(new FileInputStream(csv), csv.getName());
    System.out.println("csv rows="+rows.size());
    if(rows.size()!=3) throw new AssertionError("csv parse failed");
  }
}
