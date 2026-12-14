import java.io.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;

public class HistoryImportTest {
    static class ContentValues extends LinkedHashMap<String, Object> {}
    static class Cursor implements AutoCloseable {
        static final int FIELD_TYPE_INTEGER=1, FIELD_TYPE_FLOAT=2, FIELD_TYPE_BLOB=4;
        final ArrayList<String> columns = new ArrayList<>();
        final ArrayList<Object[]> rows = new ArrayList<>();
        int position = -1;
        Cursor(ResultSet result) throws SQLException {
            ResultSetMetaData metadata = result.getMetaData();
            for (int i=1;i<=metadata.getColumnCount();i++) columns.add(metadata.getColumnName(i));
            while (result.next()) {
                Object[] row = new Object[columns.size()];
                for (int i=0;i<row.length;i++) row[i]=result.getObject(i+1);
                rows.add(row);
            }
        }
        boolean moveToNext(){return ++position<rows.size();}
        boolean moveToFirst(){position=0;return !rows.isEmpty();}
        int getColumnIndex(String name){return columns.indexOf(name);}
        Object value(int index){return rows.get(position)[index];}
        boolean isNull(int index){return value(index)==null;}
        long getLong(int index){return value(index)==null?0:((Number)value(index)).longValue();}
        int getInt(int index){return (int)getLong(index);}
        double getDouble(int index){return ((Number)value(index)).doubleValue();}
        byte[] getBlob(int index){return (byte[])value(index);}
        String getString(int index){return (String)value(index);}
        int getType(int index){Object v=value(index);return v instanceof byte[]?4:v instanceof Float||v instanceof Double?2:v instanceof Number?1:3;}
        public void close(){}
    }
    static class SQLiteDatabase implements AutoCloseable {
        static final int OPEN_READWRITE=0, CONFLICT_ABORT=2, CONFLICT_IGNORE=4;
        final Connection connection;
        boolean successful;
        SQLiteDatabase(String path) {
            try {connection=DriverManager.getConnection("jdbc:sqlite:"+path);}
            catch (SQLException error){throw new IllegalStateException(error);}
        }
        static SQLiteDatabase openDatabase(String path,Object factory,int flags){return new SQLiteDatabase(path);}
        static boolean deleteDatabase(File file){return file.delete();}
        boolean isDatabaseIntegrityOk(){try(Cursor c=query("PRAGMA integrity_check")){return c.moveToFirst()&&"ok".equals(c.getString(0));}}
        Cursor rawQuery(String sql,String[] arguments){return query(sql,arguments==null?new Object[0]:arguments);}
        Cursor query(String sql){return query(sql,new Object[0]);}
        Cursor query(String sql,Object[] arguments) {
            try(PreparedStatement statement=connection.prepareStatement(sql)) {
                for(int i=0;i<arguments.length;i++)statement.setObject(i+1,arguments[i]);
                try(ResultSet result=statement.executeQuery()){return new Cursor(result);}
            } catch(SQLException error){throw new IllegalStateException(sql,error);}
        }
        void execSQL(String sql,Object[] arguments) {
            try(PreparedStatement statement=connection.prepareStatement(sql)) {
                for(int i=0;i<arguments.length;i++)statement.setObject(i+1,arguments[i]);
                statement.executeUpdate();
            } catch(SQLException error){throw new IllegalStateException(sql,error);}
        }
        long insert(String table,int conflict,ContentValues values) {
            ArrayList<String> columns=new ArrayList<>();
            for(String name:values.keySet())columns.add("`"+name+"`");
            String sql="INSERT "+(conflict==CONFLICT_IGNORE?"OR IGNORE ":"")+"INTO `"+table+"` ("+String.join(",",columns)+") VALUES ("+String.join(",",Collections.nCopies(values.size(),"?"))+")";
            execSQL(sql,values.values().toArray());
            try(Cursor c=query("SELECT changes(),last_insert_rowid()")){c.moveToFirst();return c.getLong(0)==0?-1:c.getLong(1);}
        }
        void beginTransaction(){try{successful=false;connection.setAutoCommit(false);}catch(SQLException e){throw new IllegalStateException(e);}}
        void setTransactionSuccessful(){successful=true;}
        void endTransaction(){try{if(successful)connection.commit();else connection.rollback();connection.setAutoCommit(true);}catch(SQLException e){throw new IllegalStateException(e);}}
        public void close(){try{connection.close();}catch(SQLException e){throw new IllegalStateException(e);}}
    }
    static class SupportSQLiteDatabase extends SQLiteDatabase {SupportSQLiteDatabase(String path){super(path);}}
    static class AyuDatabase {
        final SupportSQLiteDatabase target;
        AyuDatabase(String path){target=new SupportSQLiteDatabase(path);}
        AyuDatabase getOpenHelper(){return this;}
        SupportSQLiteDatabase getWritableDatabase(){return target;}
    }
    static class AyuData {
        static AyuDatabase database;
        static AyuDatabase getDatabase(){return database;}
    }
    static class AndroidUtilities {
        static File cache;
        static boolean stageFailure;
        static File getCacheDir(){return cache;}
        static boolean copyFile(File source,File target)throws IOException{
            Files.copy(source.toPath(),target.toPath(),StandardCopyOption.REPLACE_EXISTING);
            return !stageFailure;
        }
    }
    // PRODUCTION_CONSTANTS
    // PRODUCTION_IMPORT
    public static void main(String[] args)throws Exception {
        AndroidUtilities.cache=new File(args[2]);
        AndroidUtilities.cache.mkdirs();
        AndroidUtilities.stageFailure=args[4].equals("stage-failure");
        AyuData.database=new AyuDatabase(args[1]);
        try {
            for(int i=0;i<Integer.parseInt(args[3]);i++)System.out.println(merge(new File(args[0])));
        } finally {AyuData.database.target.close();}
    }
}
