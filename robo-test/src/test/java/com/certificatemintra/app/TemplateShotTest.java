package com.certificatemintra.app;
import android.graphics.Bitmap;
import org.junit.Test; import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner; import org.robolectric.annotation.GraphicsMode; import org.robolectric.annotation.Config;
import java.io.*;
@RunWith(RobolectricTestRunner.class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk=34)
public class TemplateShotTest {
  @Test public void shoot() throws Exception {
    CertData d = new CertData("Institute of Excellence","Certificate of Achievement","Aarav Sharma","Advanced Python Programming","Completed with Distinction","This certificate is proudly presented in recognition of outstanding dedication, successful completion of the program, and exemplary performance throughout the course.","16 December 2026","CM-2026-001","Dr. Priya Sen","Director","","","");
    for (int i=0;i<Templates.INSTANCE.getAll().size();i++){
      String[] badges={"gold","navy","emerald","red","gold"};
      Bitmap badge = android.graphics.BitmapFactory.decodeFile("/home/hatch/workspace/certificatemintra-app/native/assets/badge-"+badges[i%badges.length]+".png");
      Bitmap b = CertRenderer.INSTANCE.render(d, Templates.INSTANCE.getAll().get(i), null, null, null, 0, null, 1754, 1240, badge);
      File f = new File("/home/hatch/workspace/certificatemintra-app/qa/templates-v6/template-"+(i+1)+"-"+Templates.INSTANCE.getAll().get(i).getName().replace(' ','-')+".png");
      try(FileOutputStream o=new FileOutputStream(f)){ b.compress(Bitmap.CompressFormat.PNG,100,o); }
      System.out.println(f.getName()+" "+f.length());
    }
    // background image + opacity: pixel must move toward bg colour as opacity rises
    Bitmap bgImg = Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888);
    android.graphics.Canvas bc = new android.graphics.Canvas(bgImg);
    android.graphics.Paint bp = new android.graphics.Paint();
    bp.setShader(new android.graphics.LinearGradient(0,0,800,600,0xFF0E7C86,0xFFF59E0B,android.graphics.Shader.TileMode.CLAMP));
    bc.drawRect(0,0,800,600,bp);
    // Rectangular bands only — deliberately NO circle, so QA screenshots
    // can never again look like the app circularly masks the background.
    bp.setShader(null); bp.setColor(0xFFFFFFFF); bc.drawRect(0,0,800,70,bp);
    bp.setColor(0xFF111827); bc.drawRect(0,530,800,600,bp);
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
      File bf=new File("/home/hatch/workspace/certificatemintra-app/qa/bg-v23/template-"+(ti+1)+"-bg65.png");
      bf.getParentFile().mkdirs();
      try(FileOutputStream o=new FileOutputStream(bf)){ CertRenderer.INSTANCE.render(d,Templates.INSTANCE.getAll().get(ti),null,null,null,0,null,1754,1240,null,bgImg,0.35f).compress(Bitmap.CompressFormat.PNG,100,o); }
    }

    // v2.2 cover: portrait + landscape must fill full certificate edge-to-edge.
    // Band images prove centre-crop: only the middle band may reach any edge.
    Bitmap portrait = Bitmap.createBitmap(600,1200,Bitmap.Config.ARGB_8888);
    android.graphics.Canvas pc=new android.graphics.Canvas(portrait); android.graphics.Paint pp=new android.graphics.Paint();
    pp.setColor(0xFFFF0000); pc.drawRect(0,0,600,350,pp);
    pp.setColor(0xFF00AA55); pc.drawRect(0,350,600,850,pp);
    pp.setColor(0xFF0000FF); pc.drawRect(0,850,600,1200,pp);
    pp.setColor(0xFFFFFFFF); pc.drawRect(0,500,600,530,pp);
    Bitmap landscape = Bitmap.createBitmap(1600,700,Bitmap.Config.ARGB_8888);
    android.graphics.Canvas lc=new android.graphics.Canvas(landscape);
    pp.setColor(0xFFFF0000); lc.drawRect(0,0,250,700,pp);
    pp.setColor(0xFF00AA55); lc.drawRect(250,0,1350,700,pp);
    pp.setColor(0xFF0000FF); lc.drawRect(1350,0,1600,700,pp);
    pp.setColor(0xFFFFFFFF); lc.drawRect(700,0,730,700,pp);
    android.graphics.Rect pr=CertRenderer.INSTANCE.coverSourceRect(600,1200,1754,1240);
    android.graphics.Rect lr=CertRenderer.INSTANCE.coverSourceRect(1600,700,1754,1240);
    System.out.println("cover portrait src="+pr+" landscape src="+lr);
    if(pr.left!=0||pr.right!=600||pr.top<=0||pr.bottom>=1200) throw new AssertionError("portrait cover crop wrong "+pr);
    if(lr.top!=0||lr.bottom!=700||lr.left<=0||lr.right>=1600) throw new AssertionError("landscape cover crop wrong "+lr);
    String[] coverNames={"portrait-cover","landscape-cover"};
    Bitmap[] coverImgs={portrait,landscape};
    for(int ci=0;ci<2;ci++){
      Bitmap out=CertRenderer.INSTANCE.render(d,Templates.INSTANCE.getAll().get(0),null,null,null,0,null,1754,1240,null,coverImgs[ci],1f);
      int[][] pts={{2,2},{1751,2},{2,1237},{1751,1237},{877,2},{877,1237},{2,620},{1751,620}};
      for(int[] pt:pts){int px=out.getPixel(pt[0],pt[1]);
        if(android.graphics.Color.green(px)<120||android.graphics.Color.red(px)>90||android.graphics.Color.blue(px)>120)
          throw new AssertionError(coverNames[ci]+" edge not covered at "+pt[0]+","+pt[1]+" #"+Integer.toHexString(px));}
      File cf=new File("/home/hatch/workspace/certificatemintra-app/qa/bg-v23/"+coverNames[ci]+".png");
      cf.getParentFile().mkdirs();
      try(FileOutputStream o=new FileOutputStream(cf)){out.compress(Bitmap.CompressFormat.PNG,100,o);}
      System.out.println(coverNames[ci]+" full-cover edges PASS "+cf.length());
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
    // Excel "CSV UTF-8" export carries a BOM before the first header.
    byte[] bomCsv = "\uFEFFname,course,date\nTest User,Python,16 December 2026\n".getBytes("UTF-8");
    rows = BatchParser.INSTANCE.parse(new java.io.ByteArrayInputStream(bomCsv), "batch.csv");
    if(rows.size()!=1 || !"Test User".equals(rows.get(0).get("name"))) throw new AssertionError("BOM csv parse failed: "+rows);
    // A real Excel date cell is a serial number; it must become a readable date.
    String converted = BatchParser.INSTANCE.excelSerialToDate(46372.0);
    if(!"16 December 2026".equals(converted)) throw new AssertionError("excel serial date failed: "+converted);
    // End to end: a workbook whose date cell is a real Excel date, not text.
    java.io.File dx = new java.io.File("/home/hatch/workspace/certificatemintra-app/robo-test/fixtures/batch-excel-date.xlsx");
    rows = BatchParser.INSTANCE.parse(new FileInputStream(dx), dx.getName());
    if(rows.size()!=1 || !"16 December 2026".equals(rows.get(0).get("date")))
      throw new AssertionError("xlsx date cell parse failed: "+rows);
    System.out.println("batch BOM + excel-date regressions PASS");
    // v2.3 parser hardening: semicolon Excel CSV, UTF-16, title row,
    // friendly headers, quoted commas/newlines, blank names skipped.
    String semi="Report title;;\nFull Name;Course;Certificate ID\n\"Das, A.\";Python;1001\n;Skip;1002\n";
    rows=BatchParser.INSTANCE.parse(new java.io.ByteArrayInputStream(semi.getBytes("UTF-8")),"b.csv");
    if(rows.size()!=1||!"Das, A.".equals(rows.get(0).get("name"))||!"1001".equals(rows.get(0).get("certificate_id")))
      throw new AssertionError("semicolon/alias csv failed: "+rows);
    byte[] u16="name,course\nUtf Sixteen,Excel\n".getBytes("UTF-16LE");
    byte[] u16bom=new byte[u16.length+2]; u16bom[0]=(byte)0xFF; u16bom[1]=(byte)0xFE;
    System.arraycopy(u16,0,u16bom,2,u16.length);
    rows=BatchParser.INSTANCE.parse(new java.io.ByteArrayInputStream(u16bom),"b.csv");
    if(rows.size()!=1||!"Utf Sixteen".equals(rows.get(0).get("name"))) throw new AssertionError("utf16 csv failed: "+rows);
    String quoted="name,achievement\n\"Line One\nLine Two\",\"Done, well\"\n";
    rows=BatchParser.INSTANCE.parse(new java.io.ByteArrayInputStream(quoted.getBytes("UTF-8")),"b.csv");
    if(rows.size()!=1||!"Done, well".equals(rows.get(0).get("achievement"))) throw new AssertionError("quoted csv failed: "+rows);
    try { BatchParser.INSTANCE.parse(new java.io.ByteArrayInputStream("course\nX\n".getBytes("UTF-8")),"b.csv");
      throw new AssertionError("missing name header not rejected");
    } catch (IllegalArgumentException expected) {}
    System.out.println("parser hardening PASS");
    // Every template: rectangular bg at 100% must change all four corners
    // (no circular mask, no opaque full-page overlay hiding the photo).
    Bitmap solid=Bitmap.createBitmap(400,300,Bitmap.Config.ARGB_8888);
    new android.graphics.Canvas(solid).drawColor(0xFF00AA55);
    for(int ti=0;ti<Templates.INSTANCE.getAll().size();ti++){
      Bitmap none=CertRenderer.INSTANCE.render(d,Templates.INSTANCE.getAll().get(ti),null,null,null,0,null,876,620,null,null,0f);
      Bitmap full=CertRenderer.INSTANCE.render(d,Templates.INSTANCE.getAll().get(ti),null,null,null,0,null,876,620,null,solid,1f);
      int[][] corners={{6,6},{869,6},{6,613},{869,613}};
      for(int[] pt:corners){
        int a=none.getPixel(pt[0],pt[1]), b=full.getPixel(pt[0],pt[1]);
        if(Math.abs(android.graphics.Color.green(a)-android.graphics.Color.green(b))<25
           && Math.abs(android.graphics.Color.red(a)-android.graphics.Color.red(b))<25)
          throw new AssertionError("bg not visible at corner template "+ti+" "+pt[0]+","+pt[1]);
      }
      File bf=new File("/home/hatch/workspace/certificatemintra-app/qa/bg-v30/all-template-"+(ti+1)+"-bg100.png");
      bf.getParentFile().mkdirs();
      try(FileOutputStream o=new FileOutputStream(bf)){full.compress(Bitmap.CompressFormat.PNG,100,o);}
    }
    System.out.println("all-template rectangular bg corners PASS");
    if(Templates.INSTANCE.getAll().size()<40) throw new AssertionError("template count <40");
    // v3 background framing: focal + zoom crop must move and shrink.
    android.graphics.Rect centre=CertRenderer.INSTANCE.coverSourceRect(1600,700,1754,1240,new BgTransform(0.5f,0.5f,1f));
    android.graphics.Rect leftZoom=CertRenderer.INSTANCE.coverSourceRect(1600,700,1754,1240,new BgTransform(0f,0f,2f));
    android.graphics.Rect rightZoom=CertRenderer.INSTANCE.coverSourceRect(1600,700,1754,1240,new BgTransform(1f,1f,2f));
    if(leftZoom.left!=0||rightZoom.right!=1600||leftZoom.width()>=centre.width()||leftZoom.height()>=centre.height())
      throw new AssertionError("bg focal/zoom crop wrong "+centre+" "+leftZoom+" "+rightZoom);
    // v3 multiple logos at user positions/sizes (red left, blue right).
    Bitmap redLogo=Bitmap.createBitmap(200,100,Bitmap.Config.ARGB_8888); new android.graphics.Canvas(redLogo).drawColor(0xFFFF0000);
    Bitmap blueLogo=Bitmap.createBitmap(100,100,Bitmap.Config.ARGB_8888); new android.graphics.Canvas(blueLogo).drawColor(0xFF0000FF);
    java.util.List<LogoPlacement> logos=java.util.Arrays.asList(
      new LogoPlacement(redLogo,0.16f,0.11f,0.14f,false),
      new LogoPlacement(blueLogo,0.84f,0.11f,0.10f,true));
    Bitmap multi=CertRenderer.INSTANCE.render(d,Templates.INSTANCE.getAll().get(0),null,null,null,0,null,1754,1240,null,null,0f,logos,new BgTransform());
    int lp=multi.getPixel((int)(1754*0.16),(int)(1240*0.11));
    int rp=multi.getPixel((int)(1754*0.84),(int)(1240*0.11));
    if(android.graphics.Color.red(lp)<200||android.graphics.Color.blue(rp)<200)
      throw new AssertionError("multi-logo placement wrong "+Integer.toHexString(lp)+" "+Integer.toHexString(rp));
    File mf=new File("/home/hatch/workspace/certificatemintra-app/qa/templates-v6/multi-logo-bg-position.png");
    mf.getParentFile().mkdirs();
    try(FileOutputStream o=new FileOutputStream(mf)){ CertRenderer.INSTANCE.render(d,Templates.INSTANCE.getAll().get(13),null,null,null,0,null,1754,1240,null,bgImg,0.30f,logos,new BgTransform(0.15f,0.85f,1.8f)).compress(Bitmap.CompressFormat.PNG,100,o); }
    System.out.println("v3 bg focal/zoom + multi-logo placement PASS");
    // Long text, empty optionals, logo + two signatures, every font style.
    Bitmap logo=android.graphics.BitmapFactory.decodeFile("/home/hatch/workspace/certificatemintra-app/native/assets/badge-gold.png");
    CertData hard=new CertData("International Institute of Advanced Professional Excellence and Innovation",
      "Certificate of Outstanding Achievement and Professional Excellence",
      "Alexandria Catherine Montgomery-Williams","Advanced Full-Stack Software Engineering and Cloud Architecture",
      "Completed with Highest Distinction and Honours",
      "This certificate is proudly presented in recognition of outstanding dedication, exceptional achievement, successful completion of every module, and exemplary performance throughout the entire professional programme.",
      "16 December 2026","CM-2026-VERY-LONG-CERTIFICATE-ID-0001","Professor Dr. Priyadarshini Sen","Director of Academic Affairs",
      "Professor Jonathan Reed","Head of Department","2");
    for(int fs=0;fs<3;fs++){
      Bitmap out=CertRenderer.INSTANCE.render(hard,Templates.INSTANCE.getAll().get(0),logo,logo,logo,fs,0xFF2563EB,1754,1240,logo,bgImg,0.25f);
      File hf=new File("/home/hatch/workspace/certificatemintra-app/qa/bg-v23/long-text-font"+fs+".png");
      try(FileOutputStream o=new FileOutputStream(hf)){out.compress(Bitmap.CompressFormat.PNG,100,o);}
    }
    CertData empty=new CertData("Org","Certificate","Only Name","","","","","","","","","","");
    CertRenderer.INSTANCE.render(empty,Templates.INSTANCE.getAll().get(10),null,null,null,0,null,1754,1240,null,null,0f);
    System.out.println("long-text/empty/logo/signature/font renders PASS");
  }
}
