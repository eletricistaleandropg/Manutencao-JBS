package br.com.manutencaojbs.escala.tests;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.webkit.WebView;
import java.util.concurrent.*;
import org.json.JSONObject;

public class SmokeTests extends Instrumentation {
    private String stage;
    private final StringBuilder log=new StringBuilder();
    private Activity screen;
    private WebView web;
    @Override public void onCreate(Bundle args){super.onCreate(args);stage=args.getString("stage","configure");start();}
    private WebView find(View v){
        if(v instanceof WebView)return (WebView)v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v; for(int i=0;i<g.getChildCount();i++){WebView w=find(g.getChildAt(i));if(w!=null)return w;}}
        return null;
    }
    private String js(String script) throws Exception {
        CountDownLatch wait=new CountDownLatch(1);
        final String[] out={null};
        runOnMainSync(()->web.evaluateJavascript(script,v->{out[0]=v;wait.countDown();}));
        if(!wait.await(60,TimeUnit.SECONDS))throw new AssertionError("JS timed out");
        return out[0];
    }
    private void check(boolean good,String test){
        if(!good)throw new AssertionError(test);
        log.append("PASS ").append(test).append("\n");
        android.util.Log.i("EscalaNativeTest","PASS "+test);
    }
    private boolean yes(String code) throws Exception { return "true".equals(js(code)); }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            Intent intent=new Intent().setClassName("br.com.manutencaojbs.escala.offline","br.com.manutencaojbs.escala.offline.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            screen=startActivitySync(intent);
            runOnMainSync(()->web=find(screen.getWindow().getDecorView()));
            check(web!=null,"Atividade Android criou WebView");
            for(int i=0;i<60;i++){if(yes("typeof AndroidApp==='object'&&typeof teams==='function'&&!document.getElementById('splashJBS')"))break;Thread.sleep(1000);}
            check(yes("typeof AndroidApp==='object'&&typeof teams==='function'&&!document.getElementById('splashJBS')"),"HTML offline e animacao carregados");
            if("configure".equals(stage)){
                check(yes("document.getElementById('modeTitle').textContent==='12h alternada'&&document.getElementById('filter').disabled"),"Padrao 12h alternada sem configuracao");
                check(yes("(()=>{const mine=$('mine');mine.value='2';mine.dispatchEvent(new Event('change'));$('start').value='2027-01-02';$('entry').value='18:00';$('name2').value='N2 - Leandro';$('color2').value='#ffbb55';$('save').click();$('appearance').value='dark';$('appearance').dispatchEvent(new Event('change'));return config.mine==='2'&&document.querySelector('#filter option:checked').textContent==='N2 - Leandro'})()"),"Configura N2 e salva via ponte real");
                check(yes("(()=>{let good=true;for(let i=-28;i<28;i++){let d=parse('2027-01-02');d.setDate(d.getDate()+i);good=good&&(teams(d).includes(2)===[0,1,3,5,6,9,11].includes((i%14+14)%14));}return good})()"),"Ciclo N2 verificado em 56 dias no Android");
                check(yes("(()=>{view=new Date(2027,0,1);render();document.querySelectorAll('#days button')[1].click();return $('detail').textContent.includes('18:00')&&$('detail').textContent.includes('06:00')})()"),"Consulta de horario real");
                SharedPreferences data=getTargetContext().getSharedPreferences("escala-jbs-preferencias",Context.MODE_PRIVATE);
                JSONObject cfg=new JSONObject(data.getString("escala2x2-exemplo2-v1","{}"));
                check("2".equals(cfg.optString("mine"))&&"18:00".equals(cfg.optString("entry"))&&cfg.optJSONArray("altNames").getString(2).equals("N2 - Leandro"),"SharedPreferences persistido no sand box Android");
                check("dark".equals(data.getString("escala-jbs-aparencia-v1",null)),"Tema persistido no sand box Android");
            }else{
                check(yes("configured&&config.mine==='2'&&config.entry==='18:00'&&config.altNames[2]==='N2 - Leandro'&&config.colors[2]==='#ffbb55'&&document.body.classList.contains('theme-dark')"),"Apos encerramento e reabertura: dados e tema preservados");
                check(yes("document.getElementById('filter').value==='2'"),"Calendario retorna com equipe salva");
                check(yes("(()=>{document.getElementById('checkUpdates').click();return document.getElementById('checkUpdates').disabled})()"),"Verificacao de atualizacao inicia");
                for(int i=0;i<40;i++){if(yes("!document.getElementById('checkUpdates').disabled"))break;Thread.sleep(1000);}
                check(yes("!document.getElementById('checkUpdates').disabled&&document.getElementById('updateStatus').textContent.length>8"),"Verificacao retorna mensagem e reabilita botao");
            }
            result.putString("stream","\n"+log+"\n");finish(Activity.RESULT_OK,result);
        }catch(Throwable t){result.putString("stream","\n"+log+"FAIL "+t+"\n");finish(Activity.RESULT_CANCELED,result);}
    }
}
