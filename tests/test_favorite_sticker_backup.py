"""Exercise the favorite sticker list framing and SerializedData on the JVM."""
import re
import shutil
import subprocess
from pathlib import Path

import pytest

from java_source import java_block

JAVA = Path(__file__).resolve().parents[1] / 'TMessagesProj/src/main/java'


@pytest.fixture(scope='module')
def codec(tmp_path_factory):
    if not shutil.which('javac'):
        pytest.skip('JDK required')
    out = tmp_path_factory.mktemp('favorites')
    source = (JAVA / 'app/exteraless/utils/FaveStickersBackup.java').read_text('utf8')
    serialized = (JAVA / 'org/telegram/tgnet/SerializedData.java').read_text('utf8')
    serialized = re.sub(r'^(package |import org.telegram|\s*@Override).*$', '', serialized, flags=re.M)
    serialized = serialized.replace('public class SerializedData extends AbstractSerializedData', 'class SerializedData')
    body = java_block(source, 'private static String encode(') + java_block(source, 'private static ArrayList<TLRPC.Document> decode(')
    const = '\n'.join(re.findall('private static final int .+;', source))
    code = '''
class NativeByteBuffer {}
class BuildVars { static boolean LOGS_ENABLED; }
class FileLog { static void e(Object... data) {} }
class Base64 {
    static int NO_WRAP;
    static String encodeToString(byte[] value, int flags){return java.util.Base64.getEncoder().encodeToString(value);}
    static byte[] decode(String value, int flags){return java.util.Base64.getDecoder().decode(value);}
}
class TLRPC {
    static class Document {
        long id;
        int getObjectSize(){return 12;}
        void serializeToStream(SerializedData data){data.writeInt32(10);data.writeInt64(id);}
        static Document TLdeserialize(SerializedData data, int type, boolean strict){
            if (type!=10 || data.remaining()<8) {
                if (strict) throw new IllegalArgumentException();
                return null;
            }
            return new TL_document(data.readInt64(strict));
        }
    }
    static class TL_document extends Document { TL_document(long value){id=value;} }
}
public class FavoriteList {
    // CODEC
    public static void main(String[] args){
        int count=Integer.parseInt(args[0]);
        ArrayList<TLRPC.Document> input=new ArrayList<>();
        for(int i=0;i<count;i++)input.add(new TLRPC.TL_document(i+1));
        String backup=encode(input);
        if (args.length>1){
            byte[] data=Base64.decode(backup,0);
            backup=Base64.encodeToString(java.util.Arrays.copyOf(data,data.length-8),0);
            assert decode(backup).isEmpty():"accepted the beginning of an incomplete backup";
            return;
        }
        var restored=decode(backup);
        assert restored.size()==count:restored.size()+" of "+count;
        for(int i=0;i<count;i++)assert restored.get(i).id==input.get(i).id;
    }
}
'''
    path = out / 'FavoriteList.java'
    path.write_text('import java.util.ArrayList;\n' + serialized + code.replace('// CODEC', const + '\n' + body), 'utf8')
    subprocess.run(['javac', '-encoding', 'UTF-8', '-d', out, path], check=True)
    return out


@pytest.mark.parametrize('args', [('10001',), ('3', 'truncated'), ('3',)])
def test_favorite_sticker_list(codec, args):
    subprocess.run(['java', '-ea', '-cp', codec, 'FavoriteList', *args], check=True)
