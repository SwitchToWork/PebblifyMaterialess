"""Exercise settings reloads, drawer account order and ghost mode shortcuts."""
import shutil
import subprocess
from pathlib import Path

import pytest

from java_source import java_block


def test_reload_keeps_datacenter_rows(tmp_path):
    if not shutil.which('javac'):
        pytest.skip('JDK required')
    source = (Path(__file__).resolve().parents[1] / 'TMessagesProj/src/main/java/tw/nekomimi/nekogram/NekoConfig.java').read_text(encoding='utf-8')
    load = java_block(source, 'public static void loadConfig(')
    # No preferences in this fixture. Keep the real guard, listener registration and datacenter loop.
    load = load[:load.index('app.exteraless.config.LegacyDefaults.pin')] + load[load.index('if (!configLoaded)'):]
    data = source[source.index('public static final ArrayList<DatacenterInfo>'):source.index('// Configs')]
    java = '''import java.util.*;
class Reload {
    static Object sync=new Object();
    static boolean configLoaded;
    static int registrations;
    static class CloudSettingsHelper {static Object listener;}
    static class ApplicationLoader {static Object applicationContext;}
    static Reload getPreferences(){return new Reload();}
    void registerOnSharedPreferenceChangeListener(Object listener){registrations++;}
    // PRODUCTION
    public static void main(String[] args){
        loadConfig(true);assert datacenterInfos.isEmpty();
        ApplicationLoader.applicationContext=new Object();loadConfig(true);
        var rows=new ArrayList<>(datacenterInfos);
        assert rows.size()==5;
        rows.get(2).checking=true;rows.get(2).pingId=123;
        for(int i=0;i<20;i++)loadConfig(i%2==0);
        assert datacenterInfos.size()==5:datacenterInfos.size()+" rows for five slots";
        assert registrations==1;
        for(int i=0;i<5;i++)assert rows.get(i)==datacenterInfos.get(i)&&rows.get(i).id==i+1;
        assert datacenterInfos.get(2).checking&&datacenterInfos.get(2).pingId==123;
    }
}'''.replace('// PRODUCTION', data + java_block(source, 'public static class DatacenterInfo') + '\n' + load)
    (tmp_path / 'Reload.java').write_text(java, encoding='utf-8')
    subprocess.run(['javac', '-encoding', 'UTF-8', 'Reload.java'], cwd=tmp_path, check=True)
    subprocess.run(['java', '-ea', '-cp', '.', 'Reload'], cwd=tmp_path, check=True, timeout=10)


def test_drawer_reorder_and_ghost_shortcuts(tmp_path):
    if not shutil.which('javac'):
        pytest.skip('JDK required')
    base = Path(__file__).resolve().parents[1] / 'TMessagesProj/src/main/java/app/exteraless'
    picker = (base / 'drawer/DrawerAccountPickerView.java').read_text(encoding='utf-8')
    privacy = (base / 'settings/OpenExteraAyuMomentsActivity.java').read_text(encoding='utf-8')
    java = '''import java.util.*;
class Drawer {
    static class UserConfig {
        static final int MAX_ACCOUNT_COUNT=6;
        static UserConfig[] rows=new UserConfig[MAX_ACCOUNT_COUNT];
        static UserConfig getInstance(int i){return rows[i];}
        int loginTime;
        boolean isClientActivated(){return true;}
        void saveConfig(boolean async){}
    }
    static class PasscodeHelper {static boolean isAccountHidden(int i){return i==3;}}
    final ArrayList<Integer> accounts=new ArrayList<>(), screen=new ArrayList<>();
    final Drawer adapter=this;
    void notifyDataSetChanged(){screen.clear();screen.addAll(accounts);}
    void notifyItemMoved(int from,int to){screen.add(to,screen.remove(from));}
    static class BuiltInFeatures {
        static String GHOST_BUTTON="corner";static boolean visible=true;
        static void setBool(String key,boolean value){assert GHOST_BUTTON.equals(key);visible=value;}
    }
    static class MainMenuItem {static MainMenuItem GHOST_MODE=new MainMenuItem();int getId(){return 107;}}
    static class MainMenuLayout {
        static ArrayList<Integer> visible=new ArrayList<>(List.of(1,107,2)), hidden=new ArrayList<>();
        static ArrayList<Integer> getLayoutMutable(){return new ArrayList<>(visible);}
        static ArrayList<Integer> getHiddenItemsMutable(){return new ArrayList<>(hidden);}
        static void save(ArrayList<Integer> a,ArrayList<Integer> b){visible=a;hidden=b;}
    }
    static class PillType {static PillType GHOST=new PillType();int id;}
    static class PillStackConfig {
        static boolean active=true;
        static void setPillActive(int id,boolean value){active=value;}
        static void savePillsLayout(){}
    }
    // METHODS
    public static void main(String[] args){
        for(int i=0;i<5;i++)for(int j=0;j<5;j++){
            for(int k=0;k<6;k++){
                UserConfig.rows[k]=new UserConfig();UserConfig.rows[k].loginTime=100+k;
            }
            Drawer view=new Drawer();view.loadAccounts();
            view.swapElements(i,j);
            ArrayList<Integer> expected=new ArrayList<>(List.of(0,1,2,4,5));
            expected.add(j,expected.remove(i));
            assert expected.equals(view.screen) && expected.equals(view.accounts):i+" to "+j;
            view.loadAccounts();
            assert expected.equals(view.accounts) && UserConfig.rows[3].loginTime==103;
        }
        Drawer view=new Drawer();view.removeGhostShortcuts();view.removeGhostShortcuts();
        assert !BuiltInFeatures.visible && !PillStackConfig.active;
        assert MainMenuLayout.visible.equals(List.of(1,2)) && MainMenuLayout.hidden.equals(List.of(107));
    }
}'''.replace('// METHODS', '\n'.join([java_block(picker, 'public void loadAccounts('),
                                      java_block(picker, 'void swapElements('),
                                      java_block(privacy, 'private void removeGhostShortcuts(')]))
    (tmp_path / 'Drawer.java').write_text(java, encoding='utf-8')
    subprocess.run(['javac', '-encoding', 'UTF-8', 'Drawer.java'], cwd=tmp_path, check=True)
    subprocess.run(['java', '-ea', '-cp', '.', 'Drawer'], cwd=tmp_path, check=True, timeout=10)
