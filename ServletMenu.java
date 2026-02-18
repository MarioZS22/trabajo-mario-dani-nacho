import java.io.*;
import javax.servlet.*;
import javax.servlet.http.*;
import java.sql.*;

public class ServletMenu extends HttpServlet {

    public void doGet(HttpServletRequest req, HttpServletResponse res) 
    throws IOException, ServletException {
        
        // Recupero la sesión. Si no hay ID (no se ha logueado), lo mando al login.
        HttpSession session = req.getSession();
        Integer miId = (Integer) session.getAttribute("idJugador");
        String miNombre = (String) session.getAttribute("nombreJugador");
        
        if (miId == null) { res.sendRedirect("login.html"); return; } 

        // Uso la lógica para sacar mis estadísticas (partidas y victorias)
        LogicaOca logica = new LogicaOca();
        int[] stats = logica.obtenerEstadisticas(miId); 

        res.setContentType("text/html;charset=UTF-8");
        PrintWriter out = res.getWriter();
        
        out.println("<html><head><title>Menú Oca</title>");
        // Aquí defino todo el CSS para que quede tipo "Dark Mode" y las tarjetas de las partidas
        out.println("<style>");
        out.println("body{font-family:'Verdana'; text-align:center; background:#263238; color:white; margin:0;}");
        out.println(".stats-bar { background: #212121; padding: 15px; border-bottom: 2px solid #ffeb3b; display: flex; justify-content: space-around; align-items: center; }");
        out.println(".card{background:#37474f; margin:10px; padding:20px; width:220px; border-radius:10px; box-shadow:0 4px 8px rgba(0,0,0,0.3); vertical-align:top; position:relative;}");
        out.println(".container{display:flex; flex-wrap:wrap; justify-content:center;}");
        out.println(".btn{padding:10px; cursor:pointer; font-weight:bold; border:none; border-radius:5px; width:100%; margin-top:5px;}");
        out.println(".btn-join{background:#66bb6a; color:white;}");
        out.println(".btn-resume{background:#29b6f6; color:white;}");
        out.println(".btn-del{background:#d32f2f; color:white; width: 30px; position:absolute; top:10px; right:10px; padding:5px;}");
        out.println(".btn-create{background:#0277bd; color:white; font-size:18px; padding:15px 30px; margin:20px;}");
        out.println(".link-perfil { color:#29b6f6; text-decoration:none; font-weight:bold; font-size:14px; border: 1px solid #29b6f6; padding: 5px 10px; border-radius: 5px; }");
        out.println("</style>");
        out.println("</head><body>");
        
        // Barra superior con mis datos
        out.println("<div class='stats-bar'>");
        out.println("<div>👤 " + miNombre + "</div>");
        out.println("<div>🎲 Partidas: " + stats[0] + "</div>");
        out.println("<div>🏆 Victorias: " + stats[1] + "</div>");
        out.println("<a href='ServletPerfil' class='link-perfil'>⚙️ Mi Perfil</a>"); 
        out.println("</div>");
        
        // Botón grande para crear partida nueva
        out.println("<form action='ServletMenu' method='POST'>");
        out.println("<input type='hidden' name='accion' value='crear'>");
        out.println("<input type='submit' value='➕ CREAR NUEVA PARTIDA' class='btn btn-create'>");
        out.println("</form><hr style='border-color:#546e7a; width:80%;'>");
        
        out.println("<h3>Partidas Disponibles</h3>");
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/trabajo", "root", "");
            Statement st = con.createStatement();
            // Saco todas las partidas ordenadas por la más reciente
            ResultSet rs = st.executeQuery("SELECT * FROM partidas ORDER BY IdPartida DESC");
            
            out.println("<div class='container'>");
            while(rs.next()) {
                int idPartida = rs.getInt("IdPartida");
                String nombrePartida = rs.getString("Nombre");
                int estado = rs.getInt("Estado");
                int idGanador = rs.getInt("IdGanador");

                // Compruebo si yo ya estoy dentro de esta partida
                boolean estoyDentro = false;
                PreparedStatement psCheck = con.prepareStatement("SELECT * FROM detallespartida WHERE IdPartida=? AND IdJugador=?");
                psCheck.setInt(1, idPartida);
                psCheck.setInt(2, miId);
                if(psCheck.executeQuery().next()) estoyDentro = true;
                
                // Cuento cuántos jugadores hay en total
                PreparedStatement psCount = con.prepareStatement("SELECT COUNT(*) FROM detallespartida WHERE IdPartida=?");
                psCount.setInt(1, idPartida);
                ResultSet rsCount = psCount.executeQuery();
                rsCount.next();
                int numJugadores = rsCount.getInt(1);

                // Cambio el color del borde según el estado (verde=espera, azul=jugando, gris=fin)
                String colorBorde = (estado == 0) ? "#66bb6a" : (estado == 1 ? "#29b6f6" : "#546e7a");
                out.println("<div class='card' style='border:2px solid " + colorBorde + "'>");
                
                // Botón pequeñito para borrar la partida
                out.println("<form action='ServletMenu' method='POST' style='display:inline;'>");
                out.println("<input type='hidden' name='accion' value='borrar'>");
                out.println("<input type='hidden' name='idPartida' value='" + idPartida + "'>");
                out.println("<input type='submit' value='X' class='btn btn-del' onclick=\"return confirm('¿Borrar?');\">");
                out.println("</form>");

                out.println("<h3 style='margin-top:0;'>#" + idPartida + "</h3>");
                out.println("<p style='color:#b0bec5;'>" + nombrePartida + "</p>");
                out.println("<p style='font-size:12px;'>Jugadores: " + numJugadores + "/4</p>");

                // Lógica de botones: Unirse, Reanudar o Ver resultado
                if (estado == 2) {
                    if (idGanador == miId) out.println("<div style='color:#00e676; font-weight:bold; font-size:18px;'>🏆 ¡GANASTE!</div>");
                    else out.println("<div style='color:#ef5350; font-weight:bold;'>🏁 FINALIZADA</div>");
                } else if (estado == 1) {
                    out.println("<div style='color:#29b6f6; font-weight:bold; margin-bottom:5px;'>🔥 EN JUEGO</div>");
                    if (estoyDentro) {
                        out.println("<form action='ServletMenu' method='POST'>");
                        out.println("<input type='hidden' name='accion' value='unirse'>");
                        out.println("<input type='hidden' name='idPartida' value='" + idPartida + "'>");
                        out.println("<input type='submit' value='REANUDAR' class='btn btn-resume'>");
                        out.println("</form>");
                    } else if (numJugadores < 4) {
                        out.println("<form action='ServletMenu' method='POST'>");
                        out.println("<input type='hidden' name='accion' value='unirse'>");
                        out.println("<input type='hidden' name='idPartida' value='" + idPartida + "'>");
                        out.println("<input type='submit' value='UNIRSE' class='btn btn-join'>");
                        out.println("</form>");
                    } else {
                         out.println("<div style='color:#b0bec5;'>Lleno</div>");
                    }
                } else {
                    out.println("<div style='color:#66bb6a; font-weight:bold; margin-bottom:5px;'>🟢 ESPERANDO</div>");
                    out.println("<form action='ServletMenu' method='POST'>");
                    out.println("<input type='hidden' name='accion' value='unirse'>");
                    out.println("<input type='hidden' name='idPartida' value='" + idPartida + "'>");
                    if (estoyDentro) out.println("<input type='submit' value='ENTRAR' class='btn btn-join'>");
                    else out.println("<input type='submit' value='UNIRSE' class='btn btn-join'>");
                    out.println("</form>");
                }
                out.println("</div>");
            }
            out.println("</div>");
            con.close();
        } catch(Exception e) { e.printStackTrace(); }
        out.println("</body></html>");
    }

    public void doPost(HttpServletRequest req, HttpServletResponse res) 
    throws IOException, ServletException {
        
        HttpSession session = req.getSession();
        Integer miId = (Integer) session.getAttribute("idJugador");
        String miNombre = (String) session.getAttribute("nombreJugador");
        String accion = req.getParameter("accion");
        
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/trabajo", "root", "");
            
            // ACCIÓN: Crear partida nueva
            if ("crear".equals(accion)) {
                // Creo la partida en la tabla 'partidas'
                PreparedStatement ps = con.prepareStatement("INSERT INTO partidas (Nombre, TurnoDe, Estado) VALUES (?, ?, 0)", Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, "Partida de " + miNombre);
                ps.setInt(2, miId);
                ps.executeUpdate();
                ResultSet rs = ps.getGeneratedKeys();
                if (rs.next()) {
                    int nuevaPartida = rs.getInt(1);
                    // Me añado automáticamente como primer jugador en la casilla 1
                    Statement st = con.createStatement();
                    st.executeUpdate("INSERT INTO detallespartida (IdPartida, IdJugador, Casilla) VALUES (" + nuevaPartida + ", " + miId + ", 1)");
                    
                    // Guardo el ID en sesión y voy al juego
                    session.setAttribute("idPartidaActual", nuevaPartida);
                    res.sendRedirect("ServletJuego");
                    con.close();
                    return; 
                }
            } 
            // ACCIÓN: Unirse a una partida existente
            else if ("unirse".equals(accion)) {
                int idPartida = Integer.parseInt(req.getParameter("idPartida"));
                
                // Primero cuento cuántos hay para no pasarme de 4
                PreparedStatement psCount = con.prepareStatement("SELECT COUNT(*) FROM detallespartida WHERE IdPartida=?");
                psCount.setInt(1, idPartida);
                ResultSet rsCount = psCount.executeQuery();
                rsCount.next();
                int num = rsCount.getInt(1);
                
                // Miro si ya estoy dentro (por si le di a Reanudar)
                PreparedStatement psCheck = con.prepareStatement("SELECT * FROM detallespartida WHERE IdPartida=? AND IdJugador=?");
                psCheck.setInt(1, idPartida);
                psCheck.setInt(2, miId);
                boolean yaEstoy = psCheck.executeQuery().next();

                // Si está llena y yo no estoy dentro, me echa
                if (!yaEstoy && num >= 4) {
                    res.sendRedirect("ServletMenu");
                    con.close();
                    return;
                }

                // Me inserto en la partida (IGNORE evita error si ya estaba)
                PreparedStatement ps = con.prepareStatement("INSERT IGNORE INTO detallespartida (IdPartida, IdJugador, Casilla) VALUES (?, ?, 1)");
                ps.setInt(1, idPartida);
                ps.setInt(2, miId);
                int filas = ps.executeUpdate();
                
                // Si entro nuevo y ya somos al menos 2, cambio estado a "Jugando" (1)
                if (filas > 0 && num >= 1) {
                     PreparedStatement psUpdate = con.prepareStatement("UPDATE partidas SET Estado=1 WHERE IdPartida=?");
                     psUpdate.setInt(1, idPartida);
                     psUpdate.executeUpdate();
                }

                session.setAttribute("idPartidaActual", idPartida);
                res.sendRedirect("ServletJuego");
                con.close();
                return;
            } 
            // ACCIÓN: Borrar partida
            else if ("borrar".equals(accion)) {
                int idPartida = Integer.parseInt(req.getParameter("idPartida"));
                // Borro los detalles primero y luego la partida
                con.createStatement().executeUpdate("DELETE FROM detallespartida WHERE IdPartida=" + idPartida);
                con.createStatement().executeUpdate("DELETE FROM partidas WHERE IdPartida=" + idPartida);
            }
            con.close();
        } catch(Exception e) { e.printStackTrace(); }
        // Al final siempre vuelvo al menú para actualizar la lista
        res.sendRedirect("ServletMenu");
    }
}