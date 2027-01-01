package com.skillsprint.college.repository;
import java.sql.*;import java.nio.file.*;import java.util.*;import java.net.*;import java.util.concurrent.Callable;
/** SQLite for local development; PostgreSQL request transactions for multi-instance hosted use. */
public class SqliteStore implements AutoCloseable {
 private final Connection local;private final Object lock=new Object();private final PgSettings pg;private final ThreadLocal<Connection> scoped=new ThreadLocal<>();
 public record PgSettings(String jdbc,Properties properties,String host){}
 public SqliteStore(String path)throws Exception{
  this.pg=null;if(!path.equals(":memory:"))Files.createDirectories(Path.of(path).toAbsolutePath().getParent());
  local=DriverManager.getConnection("jdbc:sqlite:"+path);exec("PRAGMA foreign_keys=ON");exec("PRAGMA journal_mode=WAL");exec("PRAGMA busy_timeout=5000");
 }
 public SqliteStore(PgSettings pg){this.pg=Objects.requireNonNull(pg);this.local=null;}
 public boolean postgres(){return pg!=null;}
 public static PgSettings postgresSettings(String url,boolean requireTls)throws Exception{
  if(url==null||url.isBlank())throw new IllegalStateException("Hosted deployment requires DATABASE_URL.");
  URI u;try{u=URI.create(url);}catch(Exception e){throw new IllegalStateException("Invalid database configuration.");}
  if(!Set.of("postgresql","postgres").contains(u.getScheme())||u.getHost()==null||u.getRawUserInfo()==null||u.getPath()==null||!u.getPath().matches("/[A-Za-z0-9_-]+"))throw new IllegalStateException("Invalid PostgreSQL database configuration.");
  String[] credentials=u.getRawUserInfo().split(":",2);if(credentials.length!=2)throw new IllegalStateException("PostgreSQL credentials missing.");
  Properties p=new Properties();p.setProperty("user",decode(credentials[0]));p.setProperty("password",decode(credentials[1]));p.setProperty("connectTimeout","12");p.setProperty("socketTimeout","40");p.setProperty("reWriteBatchedInserts","true");p.setProperty("sslmode",requireTls?"verify-full":"disable");if(requireTls)p.setProperty("sslfactory","org.postgresql.ssl.DefaultJavaSSLFactory");
  if(!requireTls&&!Set.of("localhost","127.0.0.1").contains(u.getHost()))throw new IllegalStateException("TLS can be disabled only for a local PostgreSQL test.");
  return new PgSettings("jdbc:postgresql://"+u.getHost()+":"+(u.getPort()>0?u.getPort():5432)+u.getPath(),p,u.getHost());
 }
 private static String decode(String v){return java.net.URLDecoder.decode(v.replace("+","%2B"),java.nio.charset.StandardCharsets.UTF_8);}
 public Object lock(){return lock;}
 private Connection connection()throws SQLException{Connection c=postgres()?scoped.get():local;if(c==null)throw new SQLException("Database request context required");return c;}
 /** Advisory transaction lock serializes existing assessment invariants across Vercel workers. */
 public <T>T request(Callable<T> work)throws Exception{
  if(!postgres()||scoped.get()!=null)return work.call();
  Connection c;try{c=DriverManager.getConnection(pg.jdbc(),pg.properties());}catch(SQLException e){throw new SQLException("Hosted database connection unavailable.");}
  try(c){c.setAutoCommit(false);scoped.set(c);try(Statement s=c.createStatement()){s.execute("SET LOCAL lock_timeout='15s'");s.execute("SET LOCAL statement_timeout='35s'");s.execute("SELECT pg_advisory_xact_lock(638196271)");T out=work.call();c.commit();return out;}catch(Exception e){c.rollback();throw e;}finally{scoped.remove();}}
 }
 static void bind(PreparedStatement p,Object... args)throws SQLException{for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);}
 private String sql(String s){if(!postgres())return s;return s.replace("json_extract(q.data,'$.difficulty')","(q.data::jsonb->>'difficulty')").replace("json_extract(data,'$.difficulty')","(data::jsonb->>'difficulty')");}
 public List<Map<String,Object>> all(String sql,Object... args)throws SQLException{try(PreparedStatement p=connection().prepareStatement(sql(sql))){bind(p,args);try(ResultSet rs=p.executeQuery()){List<Map<String,Object>> result=new ArrayList<>();ResultSetMetaData m=rs.getMetaData();while(rs.next()){Map<String,Object> row=new LinkedHashMap<>();for(int i=1;i<=m.getColumnCount();i++)row.put(m.getColumnLabel(i),rs.getObject(i));result.add(row);}return result;}}}
 public Map<String,Object> one(String sql,Object... args)throws SQLException{List<Map<String,Object>> r=all(sql,args);return r.isEmpty()?null:r.getFirst();}
 public void run(String sql,Object... args)throws SQLException{try(PreparedStatement p=connection().prepareStatement(sql(sql))){bind(p,args);p.executeUpdate();}}
 public void exec(String sql)throws SQLException{try(Statement s=connection().createStatement()){s.execute(sql(sql));}}
 public void batch(String sql,List<Object[]> values)throws SQLException{Connection c=connection();boolean natural=c.getAutoCommit();if(natural)c.setAutoCommit(false);try(PreparedStatement p=c.prepareStatement(sql(sql))){for(Object[] v:values){bind(p,v);p.addBatch();}p.executeBatch();if(natural)c.commit();}catch(SQLException e){if(natural)c.rollback();throw e;}finally{if(natural)c.setAutoCommit(true);}}
 public <T>T transaction(Callable<T> work)throws Exception{Connection c=connection();if(!c.getAutoCommit()){Savepoint save=c.setSavepoint();try{T result=work.call();c.releaseSavepoint(save);return result;}catch(Exception e){c.rollback(save);throw e;}}c.setAutoCommit(false);try{T result=work.call();c.commit();return result;}catch(Exception e){c.rollback();throw e;}finally{c.setAutoCommit(true);}}
 public void close()throws SQLException{if(local!=null)local.close();}
}