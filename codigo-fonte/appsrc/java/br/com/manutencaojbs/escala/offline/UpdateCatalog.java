package br.com.manutencaojbs.escala.offline;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;
import java.net.URI;
import java.util.Locale;

/** Only stable, explicitly labeled APK releases from this project's release catalog. */
final class UpdateCatalog {
    static final String API = "https://api.github.com/repos/eletricistaleandropg/Manutencao-JBS/releases?per_page=100";
    static final String DOWNLOAD_PREFIX = "/eletricistaleandropg/Manutencao-JBS/releases/download/";
    static final class Result {
        final String message;
        final String url;
        Result(String message, String url) { this.message=message; this.url=url; }
        boolean hasUpdate() { return !url.isEmpty(); }
    }
    static Result noRelease(String installed) {
        return new Result("Nenhuma atualização APK publicada. Versão instalada: "+installed+".","");
    }
    static Result responseError(int status) {
        if(status==403 || status==429)
            return new Result("O servidor de atualizações está limitando as consultas. Tente novamente mais tarde.","");
        return new Result("O servidor de atualizações está indisponível (erro "+status+"). Tente novamente mais tarde.","");
    }
    static Result fromJson(String body,String installed) throws JSONException {
        JSONArray releases=new JSONArray(body);
        String bestVersion="",bestUrl="";
        for(int i=0;i<releases.length();i++){
            JSONObject release=releases.optJSONObject(i);
            if(release==null || release.optBoolean("draft") || release.optBoolean("prerelease"))continue;
            String tag=release.optString("tag_name");
            // PWA releases (including V1.8) must not be confused with APK releases.
            if(!tag.matches("(?i)apk-v?[0-9]{1,9}(\\.[0-9]{1,9}){1,3}"))continue;
            String version=tag.replaceFirst("(?i)^apk-v?","");
            JSONArray assets=release.optJSONArray("assets");
            if(assets==null)continue;
            String url="";
            int eligible=0;
            for(int j=0;j<assets.length();j++){
                JSONObject asset=assets.optJSONObject(j);
                if(asset==null)continue;
                String name=asset.optString("name");
                String candidate=asset.optString("browser_download_url");
                if(!name.toLowerCase(Locale.ROOT).endsWith(".apk") ||
                   !asset.optString("state","uploaded").equals("uploaded") ||
                   !validDownload(candidate,tag,name))continue;
                eligible++;
                url=candidate;
            }
            // Each APK release must publish one unambiguous universal APK.
            if(eligible!=1)continue;
            if(bestVersion.isEmpty()||compareVersion(version,bestVersion)>0){
                bestVersion=version;bestUrl=url;
            }
        }
        if(bestVersion.isEmpty())return noRelease(installed);
        if(compareVersion(bestVersion,installed)<=0)
            return new Result("Você está usando a última versão.","");
        return new Result("Nova versão APK disponível ("+bestVersion+"). Baixe e confirme a instalação da atualização.",bestUrl);
    }
    static boolean validDownload(String link,String tag,String name) {
        try {
            URI uri=new URI(link);
            return "https".equalsIgnoreCase(uri.getScheme()) &&
                "github.com".equalsIgnoreCase(uri.getHost()) &&
                uri.getPort()==-1 && uri.getUserInfo()==null &&
                uri.getRawQuery()==null && uri.getRawFragment()==null &&
                !name.contains("/") && !name.contains("\\") &&
                uri.getPath()!=null &&
                uri.getPath().equalsIgnoreCase(DOWNLOAD_PREFIX+tag+"/"+name);
        } catch(Exception e) { return false; }
    }
    static int compareVersion(String a,String b){
        String[] x=a.split("\\."),y=b.split("\\.");
        for(int i=0;i<Math.max(x.length,y.length);i++){
            int p=i<x.length?Integer.parseInt(x[i]):0,q=i<y.length?Integer.parseInt(y[i]):0;
            if(p!=q)return Integer.compare(p,q);
        }
        return 0;
    }
}
