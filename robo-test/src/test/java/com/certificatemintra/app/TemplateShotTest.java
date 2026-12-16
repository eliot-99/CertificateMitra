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
      String[] badges={"gold","navy","emerald","red","gold","gold","gold","purple","navy","red","gold","gold"};
      Bitmap badge = android.graphics.BitmapFactory.decodeFile("/home/hatch/workspace/certificatemintra-app/native/assets/badge-"+badges[i]+".png");
      Bitmap b = CertRenderer.INSTANCE.render(d, Templates.INSTANCE.getAll().get(i), null, null, null, 0, null, 1754, 1240, badge);
      File f = new File("/home/hatch/workspace/certificatemintra-app/qa/templates-v2/template-"+(i+1)+"-"+Templates.INSTANCE.getAll().get(i).getName().replace(' ','-')+".png");
      try(FileOutputStream o=new FileOutputStream(f)){ b.compress(Bitmap.CompressFormat.PNG,100,o); }
      System.out.println(f.getName()+" "+f.length());
    }
    // background image + opacity: pixel must move toward bg colour as opacity rises
    Bitmap bgImg = Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888);
    android.graphics.Canvas bc = new android.graphics.Canvas(bgImg);
    android.graphics.Paint bp = new android.graphics.Paint();
    bp.setShader(new android.graphics.LinearGradient(0,0,800,600,0xFF0E7C86,0xFFF59E0B,android.graphics.Shader.TileMode.CLAMP));
    bc.drawRect(0,0,800,600,bp);
    bp.setShader(null); bp.setColor(0xFFFFFFFF); bc.drawCircle(650,120,90,bp);
    for (int ti : new int[]{0,7,6}) {
      Bitmap none = CertRenderer.INSTANCE.render(d, Templates.INSTANCE.getAll().get(ti), null,null,null,0,null,876,620,null,null,0f);
      Bitmap low  = CertRenderer.INSTANCE.render(d, Templates.INSTANCE.getAll().get(ti), null,null,null,0,null,876,620,null,bgImg,0.18f);
      Bitmap high = CertRenderer.INSTANCE.render(d, Templates.INSTANCE.getAll().get(ti), null,null,null,0,null,876,620,null,bgImg,0.65f);
      long dLow=0,dHigh=0;
      for(int y=20;y<600;y+=17) for(int x=20;x<856;x+=17){
        int a=none.getPixel(x,y), b=low.getPixel(x,y), c=high.getPixel(x,y);
        dLow+=Math.abs(android.graphics.Color.red(a)-android.graphics.Color.red(b))+Math.abs(android.graphics.Color.green(a)-android.graphics.Color.green(b));
        dHigh+=Math.abs(android.graphics.Color.red(a)-android.graphics.Color.red(c))+Math.abs(android.graphics.Color.green(a)-android.graphics.Color.green(c));
      }
      System.out.println("bg template "+ti+" diffLow="+dLow+" diffHigh="+dHigh);
      if(dLow==0||dHigh<=dLow) throw new AssertionError("bg opacity not applied template "+ti);
      File bf=new File("/home/hatch/workspace/certificatemintra-app/qa/bg-v21/template-"+(ti+1)+"-bg65.png");
      bf.getParentFile().mkdirs();
      try(FileOutputStream o=new FileOutputStream(bf)){ CertRenderer.INSTANCE.render(d,Templates.INSTANCE.getAll().get(ti),null,null,null,0,null,1754,1240,null,bgImg,0.35f).compress(Bitmap.CompressFormat.PNG,100,o); }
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
