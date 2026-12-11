package it.atia.nastrocalculator;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.Locale;

public class PulleyActivity extends Activity {
  static final int BLACK=Color.BLACK, PANEL=Color.rgb(20,20,20), ORANGE=Color.rgb(255,100,0);
  static final String[] DIAMETERS={"40","45","50","56","63","71","80","90","100","112","125","140","150","160","180","200","224","250","280","315","355","400","450","500"};
  EditText motor,center; Spinner driver,driven,profile; TextView outputOut,ratioOut,speedOut,lengthOut,wrapOut;
  PulleyView visual; SharedPreferences prefs; boolean internal;

  @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("atia_pulley",MODE_PRIVATE);setContentView(ui());watch();calculate();}
  @Override protected void onPause(){super.onPause();prefs.edit().putString("motor",s(motor)).putString("center",s(center)).putInt("driver",driver.getSelectedItemPosition()).putInt("driven",driven.getSelectedItemPosition()).putInt("profile",profile.getSelectedItemPosition()).apply();}

  View ui(){
    ScrollView sv=new ScrollView(this);sv.setFillViewport(true);sv.setBackgroundColor(BLACK);LinearLayout root=column();root.setPadding(dp(18),dp(16),dp(18),dp(28));sv.addView(root);
    Button back=button("‹  MENU PRINCIPALE",PANEL,Color.WHITE);back.setOnClickListener(v->finish());root.addView(back,new LinearLayout.LayoutParams(-1,dp(46)));
    TextView title=txt("SIMULATORE PULEGGE",22,Color.WHITE,true);title.setGravity(17);title.setLetterSpacing(.08f);title.setPadding(0,dp(15),0,0);root.addView(title);
    TextView sub=txt("TRASMISSIONE A CINGHIA TRAPEZOIDALE",11,ORANGE,true);sub.setGravity(17);sub.setLetterSpacing(.06f);sub.setPadding(0,dp(4),0,dp(12));root.addView(sub);
    visual=new PulleyView();root.addView(visual,new LinearLayout.LayoutParams(-1,dp(255)));

    root.addView(section("PARAMETRI MODIFICABILI"));
    motor=field(root,"GIRI MOTORE","rpm","1400","motor");
    profile=labeledSpinner(root,"PROFILO CINGHIA",new String[]{"Z / 10","A / 13","B / 17","SPA","SPB","SPC"},prefs.getInt("profile",1));
    driver=labeledSpinner(root,"PULEGGIA MOTRICE — Ø PRIMITIVO",withMm(DIAMETERS),prefs.getInt("driver",6));
    driven=labeledSpinner(root,"PULEGGIA CONDOTTA — Ø PRIMITIVO",withMm(DIAMETERS),prefs.getInt("driven",13));
    center=field(root,"INTERASSE PULEGGE","mm","500","center");

    root.addView(section("RISULTATI LIVE"));
    LinearLayout r1=row();outputOut=result(r1,"GIRI PULEGGIA CONDOTTA","rpm");ratioOut=result(r1,"RAPPORTO","1 : x");root.addView(r1);
    LinearLayout r2=row();speedOut=result(r2,"VELOCITÀ CINGHIA","m/s");lengthOut=result(r2,"LUNGHEZZA CINGHIA","mm circa");root.addView(r2);
    LinearLayout r3=row();wrapOut=result(r3,"AVVOLGIMENTO PULEGGIA PICCOLA","gradi");r3.addView(new Space(this),new LinearLayout.LayoutParams(0,1,1));root.addView(r3);

    LinearLayout actions=row();Button swap=button("INVERTI PULEGGE",ORANGE,BLACK);swap.setOnClickListener(v->{int a=driver.getSelectedItemPosition();driver.setSelection(driven.getSelectedItemPosition());driven.setSelection(a);});Button reset=button("RESET",PANEL,Color.WHITE);reset.setOnClickListener(v->confirmReset());actions.addView(swap,weight());actions.addView(reset,weight());LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,dp(52));ap.setMargins(0,dp(14),0,0);root.addView(actions,ap);
    TextView note=txt("I diametri proposti seguono una serie commerciale indicativa. Per l’acquisto verifica sempre diametro primitivo, profilo della gola, numero di gole e tabella del costruttore.",12,Color.LTGRAY,false);note.setGravity(17);note.setPadding(dp(8),dp(14),dp(8),0);root.addView(note);
    return sv;
  }

  void watch(){TextWatcher w=new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){if(!internal)calculate();}public void afterTextChanged(Editable e){}};motor.addTextChangedListener(w);center.addTextChangedListener(w);AdapterView.OnItemSelectedListener l=new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int p,long id){calculate();}public void onNothingSelected(AdapterView<?> a){}};driver.setOnItemSelectedListener(l);driven.setOnItemSelectedListener(l);}
  void calculate(){try{double rpm=n(motor),C=n(center),d1=Double.parseDouble(DIAMETERS[driver.getSelectedItemPosition()]),d2=Double.parseDouble(DIAMETERS[driven.getSelectedItemPosition()]);if(rpm<=0||C<=Math.abs(d2-d1)/2.0)throw new Exception();double out=rpm*d1/d2,ratio=d2/d1,belt=Math.PI*(d1/1000.0)*rpm/60.0,L=2*C+Math.PI*(d1+d2)/2.0+Math.pow(d2-d1,2)/(4*C);double beta=Math.asin(Math.abs(d2-d1)/(2*C));double wrap=(Math.PI-2*beta)*180/Math.PI;outputOut.setText(f("%.2f",out));ratioOut.setText(f("%.3f",ratio));speedOut.setText(f("%.3f",belt));lengthOut.setText(f("%.0f",L));wrapOut.setText(f("%.1f°",wrap));visual.setPhysics((float)rpm,(float)out,(float)d1,(float)d2);}catch(Exception e){outputOut.setText("—");ratioOut.setText("—");speedOut.setText("—");lengthOut.setText("Interasse non valido");wrapOut.setText("—");visual.setPhysics(0,0,1,1);}}
  void confirmReset(){new AlertDialog.Builder(this).setTitle("Azzerare i parametri?").setMessage("Verranno ripristinati i valori iniziali della pagina Pulegge.").setNegativeButton("ANNULLA",null).setPositiveButton("RESET",(d,w)->{internal=true;motor.setText("1400");center.setText("500");profile.setSelection(1);driver.setSelection(6);driven.setSelection(13);internal=false;prefs.edit().clear().apply();visual.a1=visual.a2=visual.beltPhase=0;calculate();}).show();}

  class PulleyView extends View {Paint p=new Paint(3);float rpm1,rpm2,d1=1,d2=1,a1,a2,beltPhase;long last=System.nanoTime();PulleyView(){super(PulleyActivity.this);setBackground(box(Color.rgb(8,8,8),ORANGE,14));}void setPhysics(float r1,float r2,float x1,float x2){rpm1=r1;rpm2=r2;d1=x1;d2=x2;last=System.nanoTime();invalidate();}
    protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight(),x1=w*.27f,x2=w*.73f,cy=h*.56f,maxR=Math.min(h*.29f,w*.18f),scale=maxR/Math.max(d1,d2),r1=Math.max(dp(25),d1*scale),r2=Math.max(dp(25),d2*scale);long now=System.nanoTime();float dt=Math.min((now-last)/1e9f,.06f);last=now;a1=(a1+rpm1*6f*dt)%360;a2=(a2+rpm2*6f*dt)%360;beltPhase=(beltPhase+(float)(Math.PI*d1/1000*rpm1/60)*dt*70)%36;
      p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(5));p.setColor(Color.rgb(95,95,95));c.drawLine(x1,cy-r1,x2,cy-r2,p);c.drawLine(x1,cy+r1,x2,cy+r2,p);
      drawPulley(c,x1,cy,r1,a1,true);drawPulley(c,x2,cy,r2,a2,false);
      p.setStyle(Paint.Style.FILL);p.setColor(ORANGE);float t=(beltPhase/36f);c.drawCircle(x1+(x2-x1)*t,(cy-r1)+(r1-r2)*t,dp(6),p);
      p.setColor(Color.WHITE);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(dp(12));c.drawText(rpm1>0?f("MOTRICE  %.0f rpm",rpm1):"FERMA",x1,dp(24),p);c.drawText(rpm2>0?f("CONDOTTA  %.1f rpm",rpm2):"FERMA",x2,dp(24),p);postInvalidateOnAnimation();}
    void drawPulley(Canvas c,float x,float y,float r,float a,boolean first){p.setStyle(Paint.Style.FILL);p.setColor(first?Color.rgb(72,72,72):Color.rgb(58,58,58));c.drawCircle(x,y,r,p);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(6));p.setColor(Color.rgb(125,125,125));c.drawCircle(x,y,r-dp(4),p);c.save();c.rotate(a,x,y);p.setStrokeWidth(dp(4));p.setColor(ORANGE);c.drawLine(x,y,x+r-dp(8),y,p);p.setStyle(Paint.Style.FILL);c.drawCircle(x+r-dp(6),y,dp(7),p);c.restore();p.setColor(Color.rgb(165,165,165));c.drawCircle(x,y,dp(12),p);}}

  Spinner labeledSpinner(LinearLayout root,String label,String[] values,int selected){TextView l=txt(label,12,Color.WHITE,true);l.setPadding(dp(2),dp(7),0,dp(6));root.addView(l);Spinner s=spinner(values,selected);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(54));p.setMargins(0,0,0,dp(8));root.addView(s,p);return s;}
  Spinner spinner(String[] values,int selected){Spinner s=new Spinner(this);ArrayAdapter<String>a=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,values){public View getView(int p,View v,android.view.ViewGroup g){TextView t=(TextView)super.getView(p,v,g);t.setTextColor(Color.WHITE);t.setTextSize(16);t.setPadding(dp(14),0,dp(12),0);t.setBackground(box(PANEL,Color.rgb(55,55,55),12));return t;}};s.setAdapter(a);s.setSelection(Math.max(0,Math.min(selected,values.length-1)));return s;}
  String[] withMm(String[] in){String[] out=new String[in.length];for(int i=0;i<in.length;i++)out[i]="Ø "+in[i]+" mm";return out;}
  EditText field(LinearLayout root,String label,String unit,String fallback,String key){LinearLayout c=row();c.setGravity(Gravity.CENTER_VERTICAL);c.setPadding(dp(14),dp(7),dp(10),dp(7));c.setBackground(box(PANEL,Color.rgb(55,55,55),12));TextView l=txt(label,12,Color.WHITE,true);l.setGravity(Gravity.CENTER_VERTICAL);c.addView(l,new LinearLayout.LayoutParams(0,dp(48),1));EditText e=new EditText(this);e.setText(prefs.getString(key,fallback));e.setSelectAllOnFocus(true);e.setSingleLine();e.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);e.setTextColor(Color.WHITE);e.setTextSize(19);e.setBackgroundColor(Color.TRANSPARENT);e.setInputType(2|8192);c.addView(e,new LinearLayout.LayoutParams(dp(92),dp(48)));TextView u=txt(unit,11,ORANGE,true);u.setGravity(17);c.addView(u,new LinearLayout.LayoutParams(dp(58),dp(48)));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(64));p.setMargins(0,0,0,dp(8));root.addView(c,p);return e;}
  TextView result(LinearLayout row,String label,String unit){LinearLayout b=column();b.setGravity(17);b.setPadding(dp(5),dp(8),dp(5),dp(7));b.setBackground(box(PANEL,ORANGE,12));TextView l=txt(label,9,ORANGE,true);l.setGravity(17);b.addView(l);TextView v=txt("—",18,Color.WHITE,true);v.setGravity(17);b.addView(v,new LinearLayout.LayoutParams(-1,dp(35)));TextView u=txt(unit,10,Color.LTGRAY,false);u.setGravity(17);b.addView(u);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(100),1);p.setMargins(dp(4),dp(4),dp(4),dp(4));row.addView(b,p);return v;}
  Button button(String text,int bg,int fg){Button b=new Button(this);b.setText(text);b.setTextColor(fg);b.setTextSize(12);b.setTypeface(Typeface.DEFAULT,1);b.setBackground(box(bg,ORANGE,12));return b;}LinearLayout.LayoutParams weight(){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);p.setMargins(dp(4),0,dp(4),0);return p;}
  TextView section(String s){TextView t=txt(s,12,ORANGE,true);t.setLetterSpacing(.08f);t.setPadding(dp(2),dp(14),0,dp(9));return t;}LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);return l;}GradientDrawable box(int fill,int stroke,int radius){GradientDrawable g=new GradientDrawable();g.setColor(fill);g.setCornerRadius(dp(radius));g.setStroke(dp(1),stroke);return g;}TextView txt(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,1);return t;}double n(EditText e){return Double.parseDouble(s(e).trim().replace(',','.'));}String s(EditText e){return e.getText().toString();}String f(String x,Object...v){return String.format(Locale.ITALY,x,v);}int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
}
