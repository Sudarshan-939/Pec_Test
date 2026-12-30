package com.skillsprint.college.repository;
import java.sql.*;
import java.nio.file.*;
import java.util.*;
/** Shared lock preserves serialized SQLite request semantics. */
public class SqliteStore implements AutoCloseable {
 private final Connection connection;private final Object lock=new Object();
 public SqliteStore(String path)throws Exception{
  if(!path.equals(":memory:"))Files.createDirectories(Path.of(path).toAbsolutePath().getParent());
  connection=DriverManager.getConnection("jdbc:sqlite:"+path);exec("PRAGMA foreign_keys=ON");exec("PRAGMA journal_mode=WAL");exec("PRAGMA busy_timeout=5000");
 }
 public Object lock(){return lock;}
 static void bind(PreparedStatement p,Object... args)throws SQLException{for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);}
 public List<Map<String,Object>> all(String sql,Object... args)throws SQLException{
  try(PreparedStatement p=connection.prepareStatement(sql)){bind(p,args);try(ResultSet rs=p.executeQuery()){List<Map<String,Object>> result=new ArrayList<>();ResultSetMetaData m=rs.getMetaData();while(rs.next()){Map<String,Object> row=new LinkedHashMap<>();for(int i=1;i<=m.getColumnCount();i++)row.put(m.getColumnLabel(i),rs.getObject(i));result.add(row);}return result;}}
 }
 public Map<String,Object> one(String sql,Object... args)throws SQLException{List<Map<String,Object>> r=all(sql,args);return r.isEmpty()?null:r.getFirst();}
 public void run(String sql,Object... args)throws SQLException{try(PreparedStatement p=connection.prepareStatement(sql)){bind(p,args);p.executeUpdate();}}
 public void exec(String sql)throws SQLException{try(Statement s=connection.createStatement()){s.execute(sql);}}
 public void batch(String sql,List<Object[]> values)throws SQLException{connection.setAutoCommit(false);try(PreparedStatement p=connection.prepareStatement(sql)){for(Object[] v:values){bind(p,v);p.addBatch();}p.executeBatch();connection.commit();}catch(SQLException e){connection.rollback();throw e;}finally{connection.setAutoCommit(true);}}
 public <T> T transaction(java.util.concurrent.Callable<T> work)throws Exception{connection.setAutoCommit(false);try{T result=work.call();connection.commit();return result;}catch(Exception e){connection.rollback();throw e;}finally{connection.setAutoCommit(true);}}
 public void close()throws SQLException{connection.close();}
}