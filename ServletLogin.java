import java.io.*;
import javax.servlet.*;
import javax.servlet.http.*;
import java.sql.*;

public class ServletLogin extends HttpServlet {
    
    public void doPost(HttpServletRequest req, HttpServletResponse res) 
    throws IOException, ServletException {
        
        // Cojo los datos que me manda el formulario HTML
        String usuario = req.getParameter("usuario");
        String pass = req.getParameter("pass");
        
        try {
            // Conexión estándar a la base de datos
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/trabajo", "root", "");
            
            // Preparo la consulta para ver si el usuario y la contraseña coinciden
            PreparedStatement ps = con.prepareStatement("SELECT IdJugador FROM jugadores WHERE Nombre = ? AND Password = ?");
            ps.setString(1, usuario);
            ps.setString(2, pass);
            ResultSet rs = ps.executeQuery();
            
            // Si rs.next() es true, es que ha encontrado al usuario
            if (rs.next()) {
                int idEncontrado = rs.getInt("IdJugador");
                
                // Creo la sesión para guardar quién es el usuario y que no se pierda al cambiar de página
                HttpSession session = req.getSession();
                session.setAttribute("idJugador", idEncontrado);
                session.setAttribute("nombreJugador", usuario);
                
                // Todo correcto, le mando al menú principal
                res.sendRedirect("menu");
            } else {
                // Si no coincide, lo devuelvo al login para que pruebe otra vez
                res.sendRedirect("login.html");
            }
            con.close();
            
        } catch (Exception e) { e.printStackTrace(); }
    }
}