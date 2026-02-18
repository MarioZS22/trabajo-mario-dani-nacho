import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

public class ServletJuego extends HttpServlet {

    // Tamaño de la imagen del tablero que estoy usando
    private static final int IMG_W = 1768;
    private static final int IMG_H = 1752;
    // Cargo las coordenadas de las casillas
    private static final int[][] RECTS = buildRects();

    // Esto es un poco rollo, pero necesario: defino las coordenadas (x1,y1, x2,y2) de cada casilla en la foto
    private static int[][] buildRects() {
        int[][] r = new int[64][];
        // Aquí relleno el array con las posiciones de cada cuadrado en el tablero
        r[1]  = rect(134,1526,545,1712);  r[2]  = rect(585,1537,709,1700);  r[3]  = rect(734,1539,860,1697);
        r[4]  = rect(877,1539,1010,1700); r[5]  = rect(1027,1539,1154,1700); r[6]  = rect(1171,1547,1299,1703);
        r[7]  = rect(1321,1548,1443,1712); r[8]  = rect(1468,1564,1573,1730); r[9]  = rect(1571,1447,1737,1559);
        r[10] = rect(1562,1317,1718,1429); r[11] = rect(1558,1169,1716,1291); r[12] = rect(1562,1022,1707,1147);
        r[13] = rect(1563,887,1701,1007);  r[14] = rect(1562,743,1705,868);   r[15] = rect(1562,607,1695,721);
        r[16] = rect(1557,462,1702,579);   r[17] = rect(1562,323,1701,437);   r[18] = rect(1574,184,1702,293);
        r[19] = rect(1485,39,1591,174);    r[20] = rect(1327,25,1446,211);    r[21] = rect(1187,29,1301,210);
        r[22] = rect(1046,38,1160,216);    r[23] = rect(904,38,1018,209);     r[24] = rect(759,34,876,210);
        r[25] = rect(617,44,734,211);      r[26] = rect(481,38,589,202);      r[27] = rect(337,40,446,207);
        r[28] = rect(192,45,303,166);      r[29] = rect(42,182,206,291);      r[30] = rect(53,334,232,448);
        r[31] = rect(51,480,223,593);      r[32] = rect(53,624,226,741);      r[33] = rect(62,768,211,889);
        r[34] = rect(53,920,222,1043);     r[35] = rect(51,1070,209,1185);    r[36] = rect(54,1208,190,1325);
        r[37] = rect(184,1339,309,1470);   r[38] = rect(339,1299,453,1457);   r[39] = rect(485,1302,592,1450);
        r[40] = rect(629,1310,740,1455);   r[41] = rect(773,1308,885,1465);   r[42] = rect(917,1308,1031,1473);
        r[43] = rect(1059,1305,1179,1473); r[44] = rect(1204,1314,1330,1470); r[45] = rect(1341,1188,1494,1302);
        r[46] = rect(1327,1037,1489,1152); r[47] = rect(1338,891,1493,1000);  r[48] = rect(1342,740,1491,860);
        r[49] = rect(1348,593,1477,707);   r[50] = rect(1351,437,1501,554);   r[51] = rect(1205,273,1315,437);
        r[52] = rect(1057,276,1175,429);   r[53] = rect(909,277,1026,458);    r[54] = rect(757,275,876,449);
        r[55] = rect(611,275,724,454);     r[56] = rect(458,272,577,441);     r[57] = rect(304,453,462,573);
        r[58] = rect(309,617,454,746);     r[59] = rect(314,772,456,897);     r[60] = rect(306,924,451,1051);
        r[61] = rect(473,1060,577,1224);   r[62] = rect(614,1065,724,1226);   r[63] = rect(776,1029,988,1226);
        return r;
    }
    
    // Función auxiliar para crear el array de coordenadas
    private static int[] rect(int x1, int y1, int x2, int y2) {
        return new int[]{Math.min(x1,x2), Math.min(y1,y2), Math.max(x1,x2), Math.max(y1,y2)};
    }

    @Override
    public void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        // Recupero quién soy y en qué partida estoy
        HttpSession session = req.getSession();
        Integer miId = (Integer) session.getAttribute("idJugador");
        Integer idPartida = (Integer) session.getAttribute("idPartidaActual");
        String miNombre = (String) session.getAttribute("nombreJugador");

        // Si no estoy logueado, me manda fuera
        if (miId == null || idPartida == null) { res.sendRedirect("login.html"); return; }

        // Instancio la lógica para consultar la BD
        LogicaOca miJuego = new LogicaOca();
        int estado = miJuego.obtenerEstadoPartida(idPartida);
        HashMap<Integer, Integer> posiciones = miJuego.obtenerPosiciones(idPartida);
        boolean esMiTurno = miJuego.esMiTurno(miId, idPartida);
        int miCasillaNum = posiciones.getOrDefault(miId, 1);

        // Si vengo de tirar el dado (doPost), aquí recojo el valor para mostrarlo
        Object dadoObj = req.getAttribute("valorDado");
        String mensajeDado = "";
        if (dadoObj != null) {
            int d = Integer.parseInt(dadoObj.toString());
            if (d == 0) mensajeDado = "🚫 (Turno Perdido)";
            else mensajeDado = String.valueOf(d);
        }

        // Miro si he ganado yo
        boolean heGanadoYo = false;
        if (estado == 2) {
             Integer posMia = posiciones.get(miId);
             if (posMia != null && posMia == 63) heGanadoYo = true;
        }

        res.setContentType("text/html;charset=UTF-8");
        PrintWriter out = res.getWriter();

        // Si no es mi turno, refresco la página cada 3 segundos para ver si el otro ha tirado
        if (estado == 0 || (estado == 1 && !esMiTurno)) {
             out.println("<html><head><meta http-equiv='refresh' content='3'><title>Partida " + idPartida + "</title>");
        } else {
             out.println("<html><head><title>Partida " + idPartida + "</title>");
        }

        // --- ESTILOS CSS ---
        out.println("<style>");
        out.println("body { font-family: 'Verdana', sans-serif; text-align: center; background-color: #263238; color: white; margin:0; padding-top:10px; }");
        out.println(".boton { padding: 15px 40px; font-size: 20px; background-color: #ffeb3b; color: #f57f17; font-weight:bold; border: none; cursor: pointer; border-radius: 50px; margin-top: 20px; box-shadow: 0 4px 0 #f9a825; }");
        out.println(".boton-disabled { padding: 15px 40px; font-size: 20px; background-color: #78909c; color: #cfd8dc; font-weight:bold; border: none; cursor: not-allowed; border-radius: 50px; margin-top: 20px; }");
        
        // Estilo para el input pequeño donde meto el número para trucar el dado
        out.println(".input-cheat { padding: 10px; border-radius: 10px; border: 1px solid #546e7a; width: 60px; text-align: center; margin-left: 10px; background: #37474f; color: white; }");
        
        out.println(".btn-salir { position: fixed; top: 10px; right: 10px; background: #d32f2f; color: white; padding: 10px; text-decoration: none; border-radius: 5px; font-size: 12px; }");
        out.println(".mensaje-fin { position: fixed; top: 50%; left: 50%; transform: translate(-50%, -50%); padding: 40px; border-radius: 20px; z-index: 100; box-shadow: 0 0 50px black; text-align: center; border: 5px solid white; background: rgba(0,0,0,0.9); }");
        out.println(".gana { color: #00e676; } .pierde { color: #ff1744; }");
        // CSS para que el tablero sea responsive y mantenga la proporción
        out.println(".board-wrap{width:min(920px,95vw); margin: 0 auto;}");
        out.println(".board{position:relative; width:100%; aspect-ratio:" + IMG_W + "/" + IMG_H + "; border: 8px solid #455a64; border-radius: 14px; overflow:hidden; background:#000;}");
        out.println(".board img{position:absolute; inset:0; width:100%; height:100%; object-fit:cover; pointer-events:none;}");
        out.println(".cell{position:absolute; display:flex; justify-content:center; align-items:center;}");
        out.println(".ficha{width:30px; height:30px; border-radius:50%; border:2px solid #fff; box-shadow:2px 2px 5px #000; margin:-5px;}");
        out.println("</style></head><body>");

        out.println("<a href='menu' class='btn-salir'>SALIR AL MENÚ</a>");

        // Decido qué texto y color mostrar según el estado
        String textoEstado = "⏳";
        String colorEstado = "white";
        if (estado == 2) { textoEstado = "🏁 PARTIDA TERMINADA"; colorEstado = "#ef5350"; }
        else if (estado == 0) { textoEstado = "🟢 ESPERANDO JUGADORES..."; colorEstado = "#66bb6a"; }
        else if (esMiTurno) { textoEstado = "✅ ¡TE TOCA TIRAR!"; colorEstado = "#29b6f6"; }
        else { textoEstado = "⏳ TURNO DE OTRO JUGADOR"; colorEstado = "#bdbdbd"; }

        out.println("<h1>Partida #" + idPartida + " - " + miNombre + "</h1>");
        out.println("<h2><span style='color:" + colorEstado + "'>" + textoEstado + "</span> | Casilla: " + miCasillaNum + " | Dado: " + mensajeDado + "</h2>");

        // Si se acaba la partida, muestro cartel de ganar o perder
        if (estado == 2) {
            if (heGanadoYo) out.println("<div class='mensaje-fin gana'><h1>🏆 ¡HAS GANADO! 🏆</h1><br><a href='menu' class='boton'>SALIR</a></div>");
            else out.println("<div class='mensaje-fin pierde'><h1>💀 FIN DEL JUEGO 💀</h1><br><a href='menu' class='boton'>SALIR</a></div>");
        }

        // Aquí pinto el tablero y las fichas encima
        out.println("<div class='board-wrap'><div class='board'><img src='tablero6.jpg'>");
        
        String[] colores = {"#f44336", "#2196f3", "#4caf50", "#ffeb3b"}; 

        // Recorro todas las casillas (1 a 63)
        for (int i = 1; i <= 63; i++) {
            int[] c = RECTS[i];
            if (c == null) continue;
            // Calculo los porcentajes para posicionar el div sobre la imagen
            double l = (c[0]*100.0)/IMG_W, t = (c[1]*100.0)/IMG_H, w = ((c[2]-c[0])*100.0)/IMG_W, h = ((c[3]-c[1])*100.0)/IMG_H;
            
            out.println("<div class='cell' style='left:"+l+"%; top:"+t+"%; width:"+w+"%; height:"+h+"%;'>");
            
            // Si hay jugadores en esta casilla, pinto sus fichas
            int colorIdx = 0;
            for (Integer idJug : posiciones.keySet()) {
                Integer pos = posiciones.get(idJug);
                if (pos != null && pos == i) {
                    String bg = colores[colorIdx % 4];
                    String border = idJug.equals(miId) ? "4px solid white" : "2px solid white";
                    String zIndex = idJug.equals(miId) ? "100" : "10";
                    out.println("<div class='ficha' style='background:"+bg+"; border:"+border+"; z-index:"+zIndex+";' title='Jugador "+idJug+"'></div>");
                }
                colorIdx++;
            }
            out.println("</div>");
        }
        out.println("</div></div>");

        // Botones de acción
        if (estado == 1) {
            out.println("<form action='jugar' method='POST' style='display:flex; justify-content:center; align-items:center;'>");
            if (esMiTurno) {
                out.println("<input type='submit' value='🎲 TIRAR' class='boton'>");
                // Aquí dejo el input oculto/visible para hacer trampas si quiero probar cosas
                out.println("<input type='number' name='dadoManual' min='1' max='6' class='input-cheat' placeholder='?'>");
            }
            else out.println("<input type='submit' value='ESPERANDO...' class='boton-disabled' disabled>");
            out.println("</form>");
        } else if (estado == 0) {
             out.println("<br><div style='color:#b0bec5;'>Comparte el ID de partida para jugar con hasta 3 amigos más.</div>");
        }
        out.println("</body></html>");
    }

    @Override
    public void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        HttpSession session = req.getSession();
        Integer miId = (Integer) session.getAttribute("idJugador");
        Integer idPartida = (Integer) session.getAttribute("idPartidaActual");

        if (miId == null || idPartida == null) { res.sendRedirect("login.html"); return; }

        // Miro si he metido un valor en el input de trampas
        int dadoTrucado = 0;
        String cheat = req.getParameter("dadoManual");
        if (cheat != null && !cheat.trim().isEmpty()) {
            try { dadoTrucado = Integer.parseInt(cheat); } catch(Exception e){}
        }

        LogicaOca miJuego = new LogicaOca();
        // Le paso el dado trucado a la lógica (si es 0, lo ignorará y sacará uno random)
        int dadoSacado = miJuego.jugarTurno(miId, idPartida, dadoTrucado);
        
        // Guardo el valor para mostrarlo y vuelvo a cargar la página
        req.setAttribute("valorDado", dadoSacado);
        doGet(req, res);
    }
}