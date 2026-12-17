package br.com.manutencaojbs.escala.offline;
import org.json.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
public final class UpdateCatalogTest {
    static int count;
    static void check(boolean ok,String label) {
        if(!ok)throw new AssertionError(label);
        count++;System.out.println("OK: "+label);
    }
    static JSONObject asset(String tag,String name,String url){
        return new JSONObject().put("name",name).put("state","uploaded").put("browser_download_url",url);
    }
    static String url(String tag,String name){
        return "https://github.com"+UpdateCatalog.DOWNLOAD_PREFIX+tag+"/"+name.replace(" ","%20");
    }
    static JSONObject release(String tag,boolean draft,boolean pre,JSONObject... assets){
        return new JSONObject().put("tag_name",tag).put("draft",draft).put("prerelease",pre).put("assets",new JSONArray(java.util.Arrays.asList(assets)));
    }
    static JSONObject apk(String tag) { return release(tag,false,false,asset(tag,"Escala JBS.apk",url(tag,"Escala JBS.apk"))); }
    static UpdateCatalog.Result parse(JSONObject... releases)throws Exception {
        return UpdateCatalog.fromJson(new JSONArray(java.util.Arrays.asList(releases)).toString(),"2.1");
    }
    public static void main(String[] args)throws Exception{
        check(UpdateCatalog.fromJson(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8),"2.1").message.startsWith("Nenhuma"),"Resposta real GitHub: versões PWA não confundidas com APK");
        check(parse().message.startsWith("Nenhuma"),"Catálogo vazio");
        check(parse(release("V1.8",false,false)).message.startsWith("Nenhuma"),"Tag V1.8 maiúscula sem falso erro");
        check(!parse(release("v3.0",false,false,asset("v3.0","Escala JBS.apk",url("v3.0","Escala JBS.apk")))).hasUpdate(),"PWA com tag maior não é APK");
        check(!parse(release("apk-2.2",false,false)).hasUpdate(),"Release APK sem anexo não anuncia atualização");
        check(!parse(release("apk-2.2",true,false,asset("apk-2.2","Escala JBS.apk",url("apk-2.2","Escala JBS.apk")))).hasUpdate(),"Rascunho ignorado");
        check(!parse(release("apk-2.2",false,true,asset("apk-2.2","Escala JBS.apk",url("apk-2.2","Escala JBS.apk")))).hasUpdate(),"Pré-lançamento ignorado");
        check(!parse(apk("apk-2.1")).hasUpdate()&&parse(apk("apk-2.1")).message.contains("última versão"),"Versão instalada é atual");
        check(!parse(apk("apk-2.0.2")).hasUpdate(),"Não oferece downgrade");
        check(!parse(apk("apk-2.1.0")).hasUpdate(),"2.1 e 2.1.0 equivalentes");
        check(parse(apk("APK-V2.2")).url.equals(url("APK-V2.2","Escala JBS.apk")),"Prefixo APK-V maiúsculo válido e link direto com espaço codificado");
        check(parse(apk("apk-2.2"),apk("apk-2.10"),apk("apk-2.3")).url.equals(url("apk-2.10","Escala JBS.apk")),"Maior versão numérica, não ordenação textual");
        check(parse(apk("apk-2.2"),release("apk-3.2.1-beta",false,false),release("apk-9.1",false,false)).hasUpdate(),"Ignora lançamentos inválidos e escolhe o APK válido");
        String tag="apk-2.2";
        check(!parse(release(tag,false,false,asset(tag,"Escala JBS.apk","https://example.com/escala.apk"))).hasUpdate(),"Bloqueia download externo ao GitHub oficial");
        check(!parse(release(tag,false,false,asset(tag,"Escala JBS.apk","http://github.com"+UpdateCatalog.DOWNLOAD_PREFIX+tag+"/Escala%20JBS.apk"))).hasUpdate(),"Bloqueia HTTP");
        check(!parse(release(tag,false,false,asset(tag,"Escala JBS.apk","https://github.com/outra/conta/releases/download/"+tag+"/Escala%20JBS.apk"))).hasUpdate(),"Bloqueia outro repositório");
        check(!parse(release(tag,false,false,asset(tag,"Escala JBS.apk",url("apk-9.0","Escala JBS.apk")))).hasUpdate(),"Bloqueia tag divergente");
        check(!parse(release(tag,false,false,asset(tag,"Escala JBS.apk",url(tag,"Outro.apk")))).hasUpdate(),"Bloqueia nome divergente");
        check(!parse(release(tag,false,false,asset(tag,"Escala JBS.apk",url(tag,"Escala JBS.apk")+"?x=1"))).hasUpdate(),"Bloqueia query inesperada");
        check(parse(release(tag,false,false,asset(tag,"Escala.JBS.apk",url(tag,"Escala.JBS.apk")))).hasUpdate(),"Aceita nome sanitizado pelo GitHub");
        check(!parse(release(tag,false,false,asset(tag,"Escala JBS.apk",url(tag,"Escala JBS.apk")).put("state","new"))).hasUpdate(),"Anexo incompleto ignorado");
        check(!parse(release(tag,false,false,asset(tag,"Escala JBS.apk",url(tag,"Escala JBS.apk")),asset(tag,"Outro.apk",url(tag,"Outro.apk")))).hasUpdate(),"Dois APKs ambíguos não oferecidos");
        check(parse(release(tag,false,false,asset(tag,"Escala JBS.apk",url(tag,"Escala JBS.apk")),asset(tag,"backup.zip",url(tag,"backup.zip")))).hasUpdate(),"ZIP de backup não interfere no download APK");
        check(UpdateCatalog.responseError(429).message.contains("limitando")&&UpdateCatalog.responseError(403).message.contains("limitando"),"Limitação API diferenciada de erro de internet");
        check(UpdateCatalog.responseError(503).message.contains("503"),"Erro do servidor identificado");
        boolean malformed=false;try{UpdateCatalog.fromJson("{invalid","2.1");}catch(JSONException e){malformed=true;}
        check(malformed,"Resposta malformada diferenciada");
        System.out.println(count+" verificações do catálogo aprovadas.");
    }
}
