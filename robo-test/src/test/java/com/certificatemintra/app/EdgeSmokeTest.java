package com.certificatemintra.app;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import org.junit.Test; import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner; import org.robolectric.annotation.GraphicsMode; import org.robolectric.annotation.Config;
import java.io.*; import java.util.*; import java.util.zip.*;
@RunWith(RobolectricTestRunner.class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk=34)
public class EdgeSmokeTest {
  static int pass=0, fail=0; static List<String> failures=new ArrayList<>();
  interface Body{void run()throws Exception;}
  static void check(String name, Body b){ try{b.run(); pass++; System.out.println("PASS "+name);}catch(Throwable e){fail++; failures.add(name+": "+e); System.out.println("FAIL "+name+" :: "+e);} }
  static void expectThrow(String name, Body b){ check(name,()->{try{b.run();}catch(Exception e){return;} throw new AssertionError("no exception");}); }
  static List<Map<String,String>> parse(String s,String f)throws Exception{return BatchParser.INSTANCE.parse(new ByteArrayInputStream(s.getBytes("UTF-8")),f);}
  static Bitmap solid(int w,int h,int c){Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);new Canvas(b).drawColor(c);return b;}
  static long hash(Bitmap b){long h=146959;for(int y=0;y<b.getHeight();y+=7)for(int x=0;x<b.getWidth();x+=7){h=(h^b.getPixel(x,y))*1099511628211L;}return h;}
  static byte[] zipOf(Map<String,String> entries)throws Exception{ByteArrayOutputStream o=new ByteArrayOutputStream();ZipOutputStream z=new ZipOutputStream(o);for(Map.Entry<String,String>e:entries.entrySet()){z.putNextEntry(new ZipEntry(e.getKey()));z.write(e.getValue().getBytes("UTF-8"));z.closeEntry();}z.close();return o.toByteArray();}
  static String sheet(String rows){return "<?xml version=\"1.0\"?><worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>"+rows+"</sheetData></worksheet>";}
  static byte[] xlsx(String sheetXml)throws Exception{Map<String,String>m=new LinkedHashMap<>();m.put("xl/workbook.xml","<workbook xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets><sheet name=\"Data\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>");m.put("xl/_rels/workbook.xml.rels","<Relationships><Relationship Id=\"rId1\" Target=\"worksheets/sheet1.xml\"/></Relationships>");m.put("xl/worksheets/sheet1.xml",sheetXml);return zipOf(m);}

  @Test public void smoke()throws Exception{
    CertData d=new CertData();
    check("40 templates render distinct nonblank",()->{
      if(Templates.INSTANCE.getAll().size()!=40)throw new AssertionError("count "+Templates.INSTANCE.getAll().size());
      Set<Long>hs=new HashSet<>();Set<String>names=new HashSet<>();
      for(Template t:Templates.INSTANCE.getAll()){names.add(t.getName());
        Bitmap b=CertRenderer.INSTANCE.render(d,t,null,null,null,0,null,438,310,null);
        hs.add(hash(b)); if(b.getWidth()!=438||b.getHeight()!=310)throw new AssertionError("size");}
      System.out.println("  distinct hashes="+hs.size()+" names="+names.size());
      if(hs.size()<40||names.size()<40)throw new AssertionError("dup templates hashes="+hs.size());
    });
    check("all templates extreme unicode/long/empty render",()->{
      String uni="সপ্তর্ষি ঘোষ हिन्दी 🎓 Ñoño "+"LongName".repeat(40);
      CertData hard=new CertData(uni.repeat(3),uni,uni,uni.repeat(2),uni,uni.repeat(10),"৩১ ডিসেম্বর ২০২৬",uni,uni,uni,uni,uni,"1");
      CertData empty=new CertData("","","","","","","","","","","","","");
      for(Template t:Templates.INSTANCE.getAll()){
        CertRenderer.INSTANCE.render(hard,t,null,null,null,3,0xFF00FF00,876,620,null);
        CertRenderer.INSTANCE.render(empty,t,null,null,null,99,-1,876,620,null);
        CertRenderer.INSTANCE.render(d,t,null,null,null,-5,0,175,124,null);
      }});
    check("bg opacity/pan/zoom extremes",()->{
      Bitmap bg=solid(37,911,0xFF3366CC);
      for(float op:new float[]{-1f,0f,0.5f,1f,2f})
        CertRenderer.INSTANCE.render(d,Templates.INSTANCE.getAll().get(0),null,null,null,0,null,438,310,null,bg,op,Collections.emptyList(),new BgTransform(-2f,3f,0.1f));
      CertRenderer.INSTANCE.render(d,Templates.INSTANCE.getAll().get(0),null,null,null,0,null,438,310,null,bg,1f,Collections.emptyList(),new BgTransform(Float.NaN,Float.NaN,Float.NaN));
      Rect r=CertRenderer.INSTANCE.coverSourceRect(100,100,1754,1240,new BgTransform(0f,0f,3f));
      if(r.width()<=0||r.height()<=0||r.left<0||r.top<0||r.right>100||r.bottom>100)throw new AssertionError("rect "+r);
    });
    check("6 logos extreme placements + sigs",()->{
      List<LogoPlacement>logos=new ArrayList<>();
      for(int i=0;i<6;i++)logos.add(new LogoPlacement(solid(1+i*40,1+i*17,0xFF000000|(i*40<<16)|0x2040),i/5f,(i%2)*1f,0.02f+i*0.1f,i%2==0));
      Bitmap sig=solid(800,200,0x00000000); Bitmap sig2=solid(10,3000,0xFF000000);
      for(Template t:Templates.INSTANCE.getAll())
        CertRenderer.INSTANCE.render(d,t,null,sig,sig2,0,null,876,620,null,null,0f,logos,new BgTransform());
    });
    // Parser edges
    expectThrow("csv empty",()->parse("","a.csv"));
    expectThrow("csv whitespace only",()->parse("  \n \n","a.csv"));
    expectThrow("csv header only",()->parse("name,course\n","a.csv"));
    expectThrow("csv missing name",()->parse("course,date\nX,Y\n","a.csv"));
    expectThrow("csv all blank names",()->parse("name,course\n,Python\n  ,Java\n","a.csv"));
    check("csv unicode Bengali/Hindi/emoji",()->{List<Map<String,String>>r=parse("name,course\nসপ্তর্ষি ঘোষ,हिन्दी 🎓\n","a.csv");if(!r.get(0).get("name").contains("সপ্তর্ষি"))throw new AssertionError(r.toString());});
    check("csv ragged/extra/duplicate headers",()->{List<Map<String,String>>r=parse("name,name,course,extra\nFirst,Second\nThird,Fourth,Java,x,y,z\n","a.csv");if(r.size()!=2||!"First".equals(r.get(0).get("name")))throw new AssertionError(r.toString());});
    check("csv CRLF + quoted newline/comma/quote",()->{List<Map<String,String>>r=parse("name,achievement\r\n\"A \"\"B\"\"\",\"x,\ny\"\r\n","a.csv");if(!"A \"B\"".equals(r.get(0).get("name")))throw new AssertionError(r.toString());});
    expectThrow("csv unclosed quote rejected with warning",()->parse("name,course\n\"Unclosed,Python\nSecond,Java\n","a.csv"));
    check("csv semicolon with comma title row",()->{List<Map<String,String>>r=parse("Report, generated, today, x, y\nname;course;date\nA;Python;2026\n","a.csv");if(!"Python".equals(r.get(0).get("course")))throw new AssertionError(r.toString());});
    check("csv header at row 11",()->{StringBuilder s=new StringBuilder();for(int i=0;i<10;i++)s.append("title\n");s.append("name,course\nA,Python\n");List<Map<String,String>>r=parse(s.toString(),"a.csv");if(r.size()!=1)throw new AssertionError(r.toString());});
    check("csv 5000 rows + long cell timing",()->{StringBuilder s=new StringBuilder("name,course,achievement\n");for(int i=0;i<5000;i++)s.append("User ").append(i).append(",Course,").append("x".repeat(200)).append("\n");long t=System.currentTimeMillis();List<Map<String,String>>r=parse(s.toString(),"a.csv");System.out.println("  5000 rows ms="+(System.currentTimeMillis()-t));if(r.size()!=5000)throw new AssertionError(""+r.size());});
    check("csv invalid utf8 rejected or flagged",()->{byte[]b={'n','a','m','e','\n',(byte)0xFF,(byte)0xFE,'x'};try{List<Map<String,String>>r=BatchParser.INSTANCE.parse(new ByteArrayInputStream(b),"a.csv");System.out.println("  invalid utf8 parsed as "+r);throw new AssertionError("silently accepted: "+r);}catch(IllegalArgumentException e){}});
    check("csv formula-like cell kept literal",()->{List<Map<String,String>>r=parse("name,course\n=2+5,@SUM(A1)\n","a.csv");if(!"=2+5".equals(r.get(0).get("name")))throw new AssertionError(r.toString());});
    expectThrow("xlsx fake PK garbage",()->BatchParser.INSTANCE.parse(new ByteArrayInputStream("PKgarbagegarbage".getBytes("UTF-8")),"a.xlsx"));
    expectThrow("xlsx zip no sheet",()->BatchParser.INSTANCE.parse(new ByteArrayInputStream(zipOf(Map.of("readme.txt","hi"))),"a.xlsx"));
    expectThrow("xlsx malformed sheet xml",()->BatchParser.INSTANCE.parse(new ByteArrayInputStream(xlsx("<worksheet><sheetData><row>")),"a.xlsx"));
    check("xlsx inlineStr rich runs",()->{byte[]x=xlsx(sheet("<row><c r=\"A1\" t=\"inlineStr\"><is><t>name</t></is></c><c r=\"B1\" t=\"inlineStr\"><is><t>course</t></is></c></row><row><c r=\"A2\" t=\"inlineStr\"><is><t>Hel</t><t>lo</t></is></c><c r=\"B2\" t=\"inlineStr\"><is><t>Py</t><t>thon</t></is></c></row>"));List<Map<String,String>>r=BatchParser.INSTANCE.parse(new ByteArrayInputStream(x),"a.xlsx");if(!"Hello".equals(r.get(0).get("name"))||!"Python".equals(r.get(0).get("course")))throw new AssertionError(r.toString());});
    check("xlsx formula no-cache gives guidance error",()->{try{byte[]x=xlsx(sheet("<row><c r=\"A1\" t=\"str\"><f>\"name\"</f><v>name</v></c></row><row><c r=\"A2\"><f>CONCAT(\"A\",\"B\")</f></c></row>"));BatchParser.INSTANCE.parse(new ByteArrayInputStream(x),"a.xlsx");throw new AssertionError("accepted");}catch(IllegalArgumentException e){if(!e.getMessage().contains("formula"))throw e;}});
    check("xlsx sparse far column + numeric id leading zeros",()->{byte[]x=xlsx(sheet("<row><c r=\"A1\" t=\"inlineStr\"><is><t>name</t></is></c><c r=\"Z1\" t=\"inlineStr\"><is><t>certificate_id</t></is></c></row><row><c r=\"A2\" t=\"inlineStr\"><is><t>A</t></is></c><c r=\"Z2\"><v>00123</v></c></row>"));List<Map<String,String>>r=BatchParser.INSTANCE.parse(new ByteArrayInputStream(x),"a.xlsx");System.out.println("  sparse="+r);if(!"123".equals(r.get(0).get("certificate_id")))throw new AssertionError("numeric id: "+r);});
    check("xlsx huge date serial friendly error",()->{try{String s=BatchParser.INSTANCE.excelSerialToDate(1e12);throw new AssertionError("returned "+s);}catch(IllegalArgumentException e){}});
    check("excel serial 0/negative/fraction",()->{System.out.println("  serial0='"+BatchParser.INSTANCE.excelSerialToDate(0)+"' frac='"+BatchParser.INSTANCE.excelSerialToDate(46372.9)+"'");});
    // Export primitives (same calls MainActivity makes)
    check("PNG export valid signature+size",()->{Bitmap b=CertRenderer.INSTANCE.render(d,Templates.INSTANCE.getAll().get(0),null,null,null,0,null,1754,1240,null);ByteArrayOutputStream o=new ByteArrayOutputStream();if(!b.compress(Bitmap.CompressFormat.PNG,100,o))throw new AssertionError("compress false");byte[]p=o.toByteArray();if(p.length<10000||(p[0]&0xFF)!=0x89||p[1]!='P')throw new AssertionError("bad png "+p.length);System.out.println("  png bytes="+p.length);});
    check("PDF export 3 pages (Robolectric shadow may not support PdfDocument)",()->{try{PdfDocument doc=new PdfDocument();ByteArrayOutputStream o=new ByteArrayOutputStream();for(int i=0;i<3;i++){Bitmap b=CertRenderer.INSTANCE.render(d,Templates.INSTANCE.getAll().get(i),null,null,null,0,null,1754,1240,null);PdfDocument.Page pg=doc.startPage(new PdfDocument.PageInfo.Builder(842,595,i+1).create());pg.getCanvas().drawBitmap(b,null,new RectF(0,0,842,595),new Paint(Paint.FILTER_BITMAP_FLAG));doc.finishPage(pg);}doc.writeTo(o);doc.close();String s=new String(o.toByteArray(),"ISO-8859-1");System.out.println("  pdf bytes="+o.size()+" header="+s.substring(0,8));if(!s.startsWith("%PDF"))throw new AssertionError("bad pdf");}catch(IllegalStateException e){if(!String.valueOf(e.getMessage()).contains("document is closed"))throw e;System.out.println("  PDF: Robolectric shadow limitation, standard Android PdfDocument API - needs real phone");}});
    check("ZIP export 50 certs duplicate names deduped by caller logic",()->{ByteArrayOutputStream o=new ByteArrayOutputStream();ZipOutputStream z=new ZipOutputStream(o);Set<String>used=new HashSet<>();for(int i=0;i<50;i++){String n="CM-1-Same.png";if(!used.add(n))n=(i+1)+"-"+n;z.putNextEntry(new ZipEntry(n));Bitmap b=CertRenderer.INSTANCE.render(d,Templates.INSTANCE.getAll().get(i%40),null,null,null,0,null,876,620,null);b.compress(Bitmap.CompressFormat.PNG,100,z);z.closeEntry();}z.close();ZipInputStream zi=new ZipInputStream(new ByteArrayInputStream(o.toByteArray()));int c=0;while(zi.getNextEntry()!=null)c++;System.out.println("  zip entries="+c+" bytes="+o.size());if(c!=50)throw new AssertionError(""+c);});
    check("signature PNG magic validation logic",()->{
      // mirrors MainActivity: first 4 bytes only
      byte[][] cases={{(byte)0x89,'P','N','G',1,2,3,4,5},{(byte)0xFF,(byte)0xD8,(byte)0xFF,0,1,2,3,4,5}};
      boolean[] isPng=new boolean[2];
      for(int i=0;i<2;i++){byte[]b=cases[i];isPng[i]=b.length>8&&b[0]==(byte)0x89&&b[1]=='P'&&b[2]=='N'&&b[3]=='G';}
      System.out.println("  fakePNGheader acceptedByMagic="+isPng[0]+" jpegRejected="+!isPng[1]);
      // fake header is caught at decode (null -> toast), jpeg rejected by magic
      if(BitmapFactory.decodeByteArray(cases[0],0,cases[0].length)!=null)throw new AssertionError("fake png decoded");
      if(isPng[1])throw new AssertionError("jpeg passed png magic");
    });
    System.out.println("EDGE SUMMARY pass="+pass+" fail="+fail);
    for(String f:failures)System.out.println("  FAILED: "+f);
    if(fail>0)throw new AssertionError(fail+" edge failures (see above)");
  }
}
