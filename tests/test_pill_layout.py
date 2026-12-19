"""Run Pill Stack's actual row moves and rate registry against in-memory settings."""
import shutil
import subprocess
from pathlib import Path

import pytest

from java_source import java_block

ROOT = Path(__file__).resolve().parents[1] / 'TMessagesProj/src/main/java/app/exteraless/pillstack'


@pytest.fixture(scope='module')
def layout(tmp_path_factory):
    if not shutil.which('javac'):
        pytest.skip('JDK required')
    out = tmp_path_factory.mktemp('pill-layout')
    settings = (ROOT / 'PillStackSettingsActivity.java').read_text('utf8')
    rates = (ROOT / 'RateInstances.java').read_text('utf8')
    rates = rates[rates.index('public final class RateInstances'):rates.index('    public static PillRegistry.PillInfo describe(')]
    rates = rates.replace('public final class RateInstances', 'class RateInstances')
    move = java_block(settings, 'public boolean onMove(').replace('@NonNull ', '')
    harness = '''
import java.util.*;
class RecyclerView {
    static class ViewHolder {
        int index;
        ViewHolder(int index) { this.index=index; }
        int getAdapterPosition() { return index; }
    }
}
class PillStackConfig {
    static PillStackConfig rateInstancesRaw = new PillStackConfig();
    String raw = "100:USD>EUR;101:BTC>RUB";
    String String() { return raw; }
    void setConfigString(String value) { raw=value; }
    static List<Integer> active = new ArrayList<>(List.of(5,100,6));
    static List<Integer> hidden = new ArrayList<>();
    static List<Integer> getActivePills() { return active; }
    static List<Integer> getHiddenPills() { return hidden; }
    static void savePillsLayout() {}
}
class PillStackEvents { static void notifySettingsChanged(int id) {} }
class PillCurrencies { static String normalize(String code) { return code.trim().toUpperCase(Locale.ROOT); } }
class PillRegistry {
    record PillInfo(int id) {}
    static Map<Integer, PillInfo> registry = new HashMap<>();
    static void beginTransaction() {}
    static void endTransaction() {}
    static boolean isRegistered(int id) { return registry.containsKey(id); }
    static PillInfo getPillInfo(int id) { return registry.get(id); }
    static void register(PillInfo value) { registry.put(value.id, value); }
    static void unregister(int id) { registry.remove(id); }
}
// RATES
    static PillRegistry.PillInfo describe(Instance i) { return new PillRegistry.PillInfo(i.id); }
    static void migrateLegacyPills() {}
}
public class Layout {
    int activeStartRow=4, activeEndRow=8;
    ArrayList<Integer> activePills = new ArrayList<>(List.of(5, 6, 16, 9));
    Layout listAdapter = this;
    List<Integer> screen = new ArrayList<>(activePills);
    void notifyItemMoved(int a,int b) { screen.add(b-activeStartRow,screen.remove(a-activeStartRow)); }
    // MOVE
    boolean move(int a, int b) { return onMove(null,new RecyclerView.ViewHolder(a),new RecyclerView.ViewHolder(b)); }
    public static void main(String[] args) {
        Layout s = new Layout();
        switch(args[0]) {
            case "move" -> {
                assert s.move(4,7) && s.activePills.equals(s.screen) : s.activePills+" vs "+s.screen;
                assert s.move(7,4) && s.activePills.equals(s.screen);
            }
            case "detached" -> { assert !s.move(-1,5) && s.activePills.equals(s.screen); }
            case "reload" -> {
                RateInstances.registerAll();
                assert PillRegistry.isRegistered(100) && PillRegistry.isRegistered(101);
                PillStackConfig.rateInstancesRaw.raw="101:EUR>GBP";
                RateInstances.registerAll();
                assert !PillRegistry.isRegistered(100) && "GBP".equals(RateInstances.get(101).to);
                PillStackConfig.rateInstancesRaw.raw="";
                RateInstances.registerAll();
                assert RateInstances.getAll().isEmpty() && !PillRegistry.isRegistered(101);
            }
            case "plugin" -> {
                PillStackConfig.rateInstancesRaw.raw="";
                PillRegistry.register(new PillRegistry.PillInfo(100));
                assert !RateInstances.isRateInstance(100);
                assert RateInstances.create("BTC", "USD").id!=100;
            }
            case "restore", "replace" -> {
                if (args[0].equals("replace")) RateInstances.registerAll();
                var plugin = new PillRegistry.PillInfo(100);
                PillRegistry.register(plugin);
                RateInstances.registerAll();
                assert PillRegistry.getPillInfo(100)==plugin : "plugin replaced on reload";
                assert RateInstances.getAll().size()==2 : "lost saved pair";
                assert "BTC".equals(RateInstances.get(101).from);
                assert "USD".equals(RateInstances.get(102).from);
                assert PillStackConfig.active.contains(102) && !RateInstances.isRateInstance(100);
                RateInstances.registerAll();
                assert PillRegistry.getPillInfo(100)==plugin && RateInstances.get(102)!=null;
            }
        }
    }
}
'''
    path=out / 'Layout.java'
    path.write_text(harness.replace('// MOVE',move).replace('// RATES',rates), 'utf8')
    subprocess.run(['javac','-encoding','UTF-8','-d',out,path],check=True)
    return out


@pytest.mark.parametrize('scenario', ['move', 'detached', 'reload', 'plugin', 'restore', 'replace'])
def test_pill_layout(layout, scenario):
    subprocess.run(['java','-ea','-cp',layout,'Layout',scenario],check=True)
