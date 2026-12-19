import java.util.*;

public class AboutModeTest {
    static class BuiltInFeatures { static boolean expressive;static boolean expressiveSettings(){return expressive;} }
    static class FloatingDockConfig { static String tr(String ru,String en){return en;} }
    static class BuildVars { static String displayVersion(){return "1.7.9 v12";} }
    static class BuildConfig { static String VERSION_NAME="1.7.4";static int VERSION_CODE=1324; }
    static class PluginsConstants { static String SDK_VERSION="1.4.6.5"; }
    static class TLRPC { static int LAYER=234; }
    static class R { static class drawable { static int msg_link=1,msg_channel=2,msg_info=3,msg_download=4; } }
    static class Browser { static void openUrl(Object activity,String url){} }
    static class UniversalAdapter {}
    static class UItem {
        int id;String title,value;boolean enabled=true;
        static UItem item(int id,CharSequence title,CharSequence value){UItem i=new UItem();i.id=id;i.title=title==null?null:title.toString();i.value=value==null?null:value.toString();return i;}
        static UItem asHeader(String title){return item(0,title,null);}
        static UItem asButton(int id,String title){return item(id,title,null);}
        static UItem asButton(int id,String title,String value){return item(id,title,value);}
        static UItem asButton(int id,int icon,String title){return item(id,title,null);}
        static UItem asButton(int id,int icon,String title,String value){return item(id,title,value);}
        static UItem asShadow(String title){return item(0,title,null);}
        UItem setEnabled(boolean enabled){this.enabled=enabled;return this;}
    }
    static class ExpressiveAbout {
        String name;ExpressiveAbout(Object context,java.util.function.Consumer<String> open,java.util.function.IntUnaryOperator colors){}
        void setHeroTexts(String name,String tagline){this.name=name;}
        void addTo(ArrayList<UItem> items){items.add(UItem.asHeader(name));}
    }
    ExpressiveAbout about;
    void styleHeader(){}
    Object getParentActivity(){return null;}int getThemedColor(int key){return key;}void refreshVersions(){}
    void create(){Object context=null;
        // PRODUCTION_MODE
    }
    // PRODUCTION_ITEMS
    UItem find(List<UItem> items,int id){for(UItem i:items)if(i.id==id)return i;throw new AssertionError("Missing item "+id);}
    public static void main(String[] args){
        AboutModeTest screen=new AboutModeTest();
        BuiltInFeatures.expressive=false;screen.create();
        if(screen.about!=null)throw new AssertionError("Disabled Expressive must use standard About");
        ArrayList<UItem> items=new ArrayList<>();screen.fillItems(items,null);
        if(!"materialless".equals(items.get(0).title))throw new AssertionError("Wrong client name");
        if(!"1.7.9 v12".equals(screen.find(items,-101).value))throw new AssertionError("Wrong displayed revision");
        if(!"1324".equals(screen.find(items,-102).value))throw new AssertionError("Wrong build code");
        if(!"1.4.6.5".equals(screen.find(items,-104).value))throw new AssertionError("Wrong plugin API");
        if(screen.find(items,-102).enabled)throw new AssertionError("Build information must not look like a dead action");
        for(int id=1;id<=6;id++)if(!screen.find(items,id).enabled)throw new AssertionError("Link disabled: "+id);
        BuiltInFeatures.expressive=true;screen.create();
        if(screen.about==null||!"materialless".equals(screen.about.name))throw new AssertionError("Expressive About must use materialless");
        BuiltInFeatures.expressive=false;screen.create();
        if(screen.about!=null)throw new AssertionError("A rebuilt screen must restore standard About");
        System.out.println("About mode and identity: all checks passed");
    }
}
