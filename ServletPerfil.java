import java.io.*;
import javax.servlet.*;
import javax.servlet.http.*;
import java.sql.*;

public class ServletPerfil extends HttpServlet {

    public void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        res.setContentType("text/html;charset=UTF-8");
        PrintWriter out = res.getWriter();
        
        // Recupero la sesión para saber quién está intentando editar su perfil
        HttpSession session = req.getSession();
        Integer miId = (Integer) session.getAttribute("idJugador");
        String miNombre = (String) session.getAttribute("nombreJugador"); 

        // Si no está logueado, patada al login
        if (miId == null) {
            res.sendRedirect("login.html");
            return;
        }

        out.println("<html><head><title>Mi Perfil</title>");
        // Estilos CSS parecidos al menú (modo oscuro)
        out.println("<style>");
        out.println("body{font-family:'Verdana'; text-align:center; background:#263238; color:white; margin:0; padding-top:50px;}");
        out.println(".container { background:#37474f; width: 350px; padding: 30px; margin: auto; border: 1px solid #546e7a; border-radius: 10px; box-shadow: 0 4px 8px rgba(0,0,0,0.5); }");
        out.println("h2 { color: #29b6f6; }");
        out.println("label { display: block; text-align: left; margin-bottom: 5px; color: #b0bec5; font-size: 14px; }");
        out.println("input { width: 100%; padding: 10px; margin-bottom: 20px; border-radius: 5px; border: none; background: #cfd8dc; color: #333; }");
        out.println("button { width: 100%; padding: 12px; background: #29b6f6; color: white; border: none; cursor: pointer; font-weight: bold; border-radius: 5px; font-size: 16px; }");
        out.println("button:hover { background: #0288d1; }");
        out.println(".btn-volver { display: inline-block; margin-top: 20px; color: #b0bec5; text-decoration: none; font-size: 14px; }");
        out.println(".btn-volver:hover { color: white; }");
        out.println("</style>");
        out.println("</head><body>");

        out.println("<div class='container'>");
        out.println("<h2>⚙️ Editar Perfil</h2>");

        // Aquí compruebo si hay algún mensaje (error o éxito) que mostrar
        String msg = (String) req.getAttribute("mensaje");
        if (msg != null) {
            // Si es error lo pongo rojo, si es éxito verde
            String color = msg.startsWith("Error") || msg.startsWith("⛔") ? "#ef5350" : "#66bb6a";
            out.println("<p style='color:" + color + "; font-weight:bold; background:rgba(0,0,0,0.2); padding:10px; border-radius:5px;'>" + msg + "</p>");
        }

        out.println("<form action='ServletPerfil' method='POST'>");
        
        // Pongo el valor del nombre actual para que no tenga que escribirlo de cero
        out.println("<label>Tu Usuario / Nick:</label>");
        out.println("<input type='text' name='nuevoNick' value='" + miNombre + "' required>");
        
        out.println("<hr style='border-color:#546e7a; margin-bottom:20px;'>");

        // Pido la contraseña actual por seguridad
        out.println("<label>Contraseña Actual (Obligatoria para guardar):</label>");
        out.println("<input type='password' name='passActual' required>");
        
        // La nueva contraseña es opcional
        out.println("<label>Nueva Contraseña (Opcional):</label>");
        out.println("<input type='password' name='passNueva' placeholder='Déjalo vacío si no quieres cambiarla'>");
        
        out.println("<button type='submit'>Guardar Cambios</button>");
        out.println("</form>");

        out.println("<a href='menu' class='btn-volver'>⬅ Volver al Menú Principal</a>");
        
        out.println("</div>");
        out.println("</body></html>");
    }

    public void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        res.setContentType("text/html;charset=UTF-8");
        
        HttpSession session = req.getSession();
        Integer miId = (Integer) session.getAttribute("idJugador");
        String nombreSesion = (String) session.getAttribute("nombreJugador");

        if (miId == null) { res.sendRedirect("login.html"); return; }

        // Recojo lo que me manda el formulario
        String nuevoNick = req.getParameter("nuevoNick");
        String passActual = req.getParameter("passActual");
        String passNueva = req.getParameter("passNueva");
        
        String mensaje = "";

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/trabajo", "root", "");

            // 1. Primero compruebo que la contraseña actual sea la correcta
            PreparedStatement psCheck = con.prepareStatement("SELECT * FROM jugadores WHERE IdJugador=? AND Password=?");
            psCheck.setInt(1, miId);
            psCheck.setString(2, passActual);
            ResultSet rs = psCheck.executeQuery();
            
            if (rs.next()) {
                // Si entra aquí, la contraseña es buena.

                // 2. Si ha cambiado el nombre, miro que no esté cogido por otro jugador
                if (!nuevoNick.equals(nombreSesion)) {
                    PreparedStatement psDup = con.prepareStatement("SELECT * FROM jugadores WHERE Nombre=? AND IdJugador!=?");
                    psDup.setString(1, nuevoNick);
                    psDup.setInt(2, miId);
                    if (psDup.executeQuery().next()) {
                        mensaje = "⛔ Error: El nick '" + nuevoNick + "' ya está ocupado.";
                        req.setAttribute("mensaje", mensaje);
                        doGet(req, res); // Vuelvo al formulario con el error
                        con.close();
                        return;
                    }
                }

                // 3. Preparo la actualización
                // Si la nueva pass está vacía, dejo la vieja (passActual). Si no, pongo la nueva.
                String passFinal = (passNueva == null || passNueva.trim().isEmpty()) ? passActual : passNueva;

                PreparedStatement psUp = con.prepareStatement("UPDATE jugadores SET Nombre=?, Password=? WHERE IdJugador=?");
                psUp.setString(1, nuevoNick);
                psUp.setString(2, passFinal);
                psUp.setInt(3, miId);
                psUp.executeUpdate();
                
                // IMPORTANTE: Actualizo la sesión para que el nombre cambie arriba a la derecha al instante
                session.setAttribute("nombreJugador", nuevoNick);
                
                mensaje = "¡Perfil actualizado con éxito!";
            } else {
                mensaje = "Error: La contraseña actual no es correcta.";
            }
            con.close();

        } catch (Exception e) {
            mensaje = "Error SQL: " + e.getMessage();
        }

        // Guardo el mensaje y recargo la página
        req.setAttribute("mensaje", mensaje);
        doGet(req, res);
    }
}