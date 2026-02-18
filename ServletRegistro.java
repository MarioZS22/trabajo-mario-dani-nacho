import java.io.*;
import javax.servlet.*;
import javax.servlet.http.*;
import java.sql.*;

public class ServletRegistro extends HttpServlet {

    // Este método enseña la pantalla de registro
    public void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        res.setContentType("text/html;charset=UTF-8");
        PrintWriter out = res.getWriter();

        // Miro si el usuario ya había escrito algo en el campo 'nick'.metodo nick previo 
        // Esto sirve para que, si falla el registro, no se le borre lo que escribió.
        String nickPrevio = req.getParameter("nick");
        if (nickPrevio == null) { 
            nickPrevio = ""; 
        }

        out.println("<html><head><title>Registro Oca</title>");
        out.println("<style>");
        out.println("body{font-family:'Verdana'; text-align:center; background:#263238; color:white; padding-top:50px;}");
        out.println(".box{background:#37474f; padding:30px; width:300px; margin:auto; border-radius:10px; border:1px solid #546e7a; box-shadow: 0 4px 8px rgba(0,0,0,0.5);}");
        out.println("h2 { color: #29b6f6; }");
        out.println("input{width:100%; padding:10px; margin-bottom:15px; border-radius:5px; border:none;}");
        out.println("button{width:100%; padding:10px; background:#29b6f6; border:none; color:white; font-weight:bold; cursor:pointer; border-radius:5px;}");
        out.println("button:hover { background: #0288d1; }");
        out.println("</style>");
        out.println("</head><body>");
        
        out.println("<div class='box'>");
        out.println("<h2>📝 Crear Cuenta</h2>");

        // Si vengo del doPost porque hubo un fallo (ej: nombre repetido), aquí muestro el mensaje
        String error = (String) req.getAttribute("error");
        if (error != null) {
            out.println("<p style='color:#ef5350; font-weight:bold; background:rgba(0,0,0,0.2); padding:10px; border-radius:5px;'>" + error + "</p>");
        }

        out.println("<form action='ServletRegistro' method='POST'>");
        
        // Aquí pongo value=nickPrevio para rellenar el campo automáticamente si ya había escrito algo
        out.println("<input type='text' name='nick' value='" + nickPrevio + "' placeholder='Elige tu Nombre de Usuario' required>");
        
        out.println("<input type='password' name='pass' placeholder='Elige tu Contraseña' required>");
        out.println("<button type='submit'>Registrarse</button>");
        out.println("</form>");
        
        out.println("<br><a href='login.html' style='color:#b0bec5; text-decoration:none;'>¿Ya tienes cuenta? Inicia Sesión</a>");
        out.println("</div>");
        
        out.println("</body></html>");
    }

    // Este método procesa los datos cuando le das al botón
    public void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        res.setContentType("text/html;charset=UTF-8");
        
        String nuevoNombre = req.getParameter("nick");
        String nuevaPass = req.getParameter("pass");

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/trabajo", "root", "");

            // Primero compruebo si ese nombre ya existe en la base de datos
            PreparedStatement psCheck = con.prepareStatement("SELECT * FROM jugadores WHERE Nombre = ?");
            psCheck.setString(1, nuevoNombre);
            //si al hacer la consulta aparece es porque ya existe por tanto hacemos el if
            if (psCheck.executeQuery().next()) {
                // Si entra aquí, es que el nombre está cogido
                req.setAttribute("error", "⛔ El usuario '" + nuevoNombre + "' ya está cogido.");
                
                // Vuelvo a llamar a doGet para que pinte el formulario otra vez con el error
                doGet(req, res); 
                
                con.close();
                return; 
            }

            // Si no existe, lo inserto en la tabla
            String sqlInsert = "INSERT INTO jugadores (Nombre, Password) VALUES (?, ?)"; 
            PreparedStatement psInsert = con.prepareStatement(sqlInsert);
            psInsert.setString(1, nuevoNombre);
            psInsert.setString(2, nuevaPass);
            psInsert.executeUpdate();
            
            con.close();
            
            // Si todo ha ido bien, le mando al login para que entre
            res.sendRedirect("login.html");

        } catch (Exception e) {
            // Si falla la SQL, muestro el error en el formulario también
            req.setAttribute("error", "Error SQL: " + e.getMessage());
            doGet(req, res);
        }
    }
}