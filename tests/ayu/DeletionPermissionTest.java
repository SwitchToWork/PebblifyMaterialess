import java.util.*;
import com.radolyn.ayugram.utils.AyuState;
import org.telegram.messenger.UserConfig;

public class DeletionPermissionTest {
    static void invoke(String method,int account,Object... params)throws Exception {
        for(java.lang.reflect.Method candidate:AyuState.class.getDeclaredMethods()) {
            if(!candidate.getName().equals(method))continue;
            if(candidate.getParameterCount()==params.length+1){
                Object[] args=new Object[params.length+1];args[0]=account;System.arraycopy(params,0,args,1,params.length);candidate.invoke(null,args);return;
            }
        }
        UserConfig.selectedAccount=account;
        for(java.lang.reflect.Method candidate:AyuState.class.getDeclaredMethods())if(candidate.getName().equals(method)&&candidate.getParameterCount()==params.length){candidate.invoke(null,params);return;}
        throw new AssertionError("Missing API: "+method);
    }
    static boolean check(String method,int account,long dialog,int id)throws Exception {
        for(java.lang.reflect.Method candidate:AyuState.class.getDeclaredMethods())if(candidate.getName().equals(method)&&candidate.getParameterCount()==3)return (boolean)candidate.invoke(null,account,dialog,id);
        UserConfig.selectedAccount=account;
        return (boolean)AyuState.class.getDeclaredMethod(method,long.class,int.class).invoke(null,dialog,id);
    }
    public static void main(String[] args)throws Exception {
        invoke("permitDeleteMessage",0,-77L,123);
        if(check("isDeletePermitted",1,-77,123))throw new AssertionError("Deletion permission crossed accounts");
        if(!check("isDeletePermitted",0,-77,123))throw new AssertionError("Original permission was lost");
        UserConfig.users[0]=300;
        if(check("isDeletePermitted",0,-77,123))throw new AssertionError("Deletion permission crossed account owners");
        invoke("keepDeletedMessages",0,-77L,new ArrayList<>(Arrays.asList(123)));
        if(check("isDeleteKept",1,-77,123))throw new AssertionError("Keep-locally state crossed accounts");
        invoke("releaseKeptMessages",1,-77L);
        if(!check("isDeleteKept",0,-77,123))throw new AssertionError("Another account released kept messages");
        invoke("permitDeleteMessage",0,-88L,42);invoke("permitDeleteMessage",1,-88L,42);invoke("messageDeleted",1,-88L,42);
        if(!check("isDeletePermitted",0,-88,42)||check("isDeletePermitted",1,-88,42))throw new AssertionError("Delete completion consumed another account's permission");
        System.out.println("Ayu deletion permission ownership: all checks passed");
    }
}
