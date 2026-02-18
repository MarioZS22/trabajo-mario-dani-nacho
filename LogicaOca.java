import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class LogicaOca {
    
    // Datos para conectar a la base de datos local
    private String url = "jdbc:mysql://localhost:3306/trabajo";
    private String user = "root";
    private String pass = ""; 

    // Consulto el estado para saber si la partida está en juego o acabada
    public int obtenerEstadoPartida(int idPartida) {
        int estado = 0; 
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(url, user, pass);
            // Saco el estado de la tabla partidas
            PreparedStatement ps = con.prepareStatement("SELECT Estado FROM partidas WHERE IdPartida = ?");
            ps.setInt(1, idPartida);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) estado = rs.getInt("Estado");
            con.close();
        } catch (Exception e) { e.printStackTrace(); }
        return estado;
    }

    // Este método me devuelve un mapa con dónde está cada jugador
    public HashMap<Integer, Integer> obtenerPosiciones(int idPartida) {
        HashMap<Integer, Integer> mapa = new HashMap<>();
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(url, user, pass);
            // Pillo todos los jugadores de la partida
            PreparedStatement ps = con.prepareStatement("SELECT IdJugador, Casilla FROM detallespartida WHERE IdPartida = ? ORDER BY IdJugador ASC");
            ps.setInt(1, idPartida);
            ResultSet rs = ps.executeQuery();
            // Los meto en el mapa
            while (rs.next()) mapa.put(rs.getInt("IdJugador"), rs.getInt("Casilla"));
            con.close();
        } catch (Exception e) { e.printStackTrace(); }
        return mapa;
    }

    // Compruebo si es mi turno mirando la base de datos
    public boolean esMiTurno(int idJugador, int idPartida) {
        boolean esMio = false;
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(url, user, pass);
            PreparedStatement ps = con.prepareStatement("SELECT TurnoDe FROM partidas WHERE IdPartida = ?");
            ps.setInt(1, idPartida);
            ResultSet rs = ps.executeQuery();
            // Si el ID del turno coincide con el mío, devuelvo true
            if (rs.next()) if (rs.getInt("TurnoDe") == idJugador) esMio = true;
            con.close();
        } catch (Exception e) { e.printStackTrace(); }
        return esMio;
    }

    // Saco cuántas partidas ha jugado y ganado el usuario para el perfil
    public int[] obtenerEstadisticas(int idJugador) {
        int[] stats = {0, 0};
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(url, user, pass);
            // Primero cuento las jugadas
            PreparedStatement ps1 = con.prepareStatement("SELECT COUNT(*) FROM detallespartida WHERE IdJugador = ?");
            ps1.setInt(1, idJugador);
            ResultSet rs1 = ps1.executeQuery();
            if (rs1.next()) stats[0] = rs1.getInt(1);
            // Luego cuento las ganadas
            PreparedStatement ps2 = con.prepareStatement("SELECT COUNT(*) FROM partidas WHERE IdGanador = ?");
            ps2.setInt(1, idJugador);
            ResultSet rs2 = ps2.executeQuery();
            if (rs2.next()) stats[1] = rs2.getInt(1);
            con.close();
        } catch (Exception e) { e.printStackTrace(); }
        return stats;
    }

    // Método principal para tirar el dado y mover la ficha
    public int jugarTurno(int idJugador, int idPartida, int dadoTrucado) {
        
        // Si la partida no está activa, me salgo
        if (obtenerEstadoPartida(idPartida) != 1) return -1;
        // Si no me toca a mí, tampoco hago nada
        if (!esMiTurno(idJugador, idPartida)) return -1;

        int nuevaPos = 0;
        int dado = 0;
        boolean tiraOtraVez = false; 
        int castigo = 0; // Variable para guardar los turnos de castigo (0 = libre)

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(url, user, pass);

            // 1. REVISIÓN DE CASTIGOS PREVIOS
            // Miro si tengo turnos pendientes de castigo en la BD
            PreparedStatement psCheck = con.prepareStatement("SELECT Casilla, TurnosCastigo FROM detallespartida WHERE IdJugador = ? AND IdPartida = ?");
            psCheck.setInt(1, idJugador);
            psCheck.setInt(2, idPartida);
            ResultSet rsCheck = psCheck.executeQuery();
            
            int posActual = 1;
            int turnosPendientes = 0;

            if (rsCheck.next()) {
                posActual = rsCheck.getInt("Casilla");
                turnosPendientes = rsCheck.getInt("TurnosCastigo");
            }

            // Si tengo castigo, resto uno a la cuenta y paso turno sin moverme
            if (turnosPendientes > 0) {
                PreparedStatement psResta = con.prepareStatement("UPDATE detallespartida SET TurnosCastigo = ? WHERE IdJugador = ? AND IdPartida = ?");
                psResta.setInt(1, turnosPendientes - 1);
                psResta.setInt(2, idJugador);
                psResta.setInt(3, idPartida);
                psResta.executeUpdate();

                pasarAlSiguienteJugador(con, idPartida, idJugador);
                con.close();
                return 0; // Devuelvo 0 para avisar que perdí el turno
            }

            // Lógica especial del Pozo (31): si estoy solo, paso turno hasta que venga otro
            if (posActual == 31) {
                PreparedStatement psPozo = con.prepareStatement("SELECT COUNT(*) FROM detallespartida WHERE IdPartida=? AND Casilla=31 AND IdJugador != ?");
                psPozo.setInt(1, idPartida);
                psPozo.setInt(2, idJugador);
                ResultSet rsPozo = psPozo.executeQuery();
                rsPozo.next();
                int compañeros = rsPozo.getInt(1);

                if (compañeros == 0) {
                    pasarAlSiguienteJugador(con, idPartida, idJugador);
                    con.close();
                    return 0; 
                }
            }

            // Aquí miro si uso el dado trucado o uno aleatorio
            if (dadoTrucado >= 1 && dadoTrucado <= 6) {
                dado = dadoTrucado; // Trampa activada
            } else {
                dado = (int)(Math.random() * 6) + 1; // Tirada normal
            }

            nuevaPos = posActual + dado;
            
            // Si me paso del 63, reboto hacia atrás
            if (nuevaPos > 63) nuevaPos = 63 - (nuevaPos - 63);

            // --- REGLAS DEL JUEGO ---
            if (nuevaPos == 6)        { nuevaPos = 12; tiraOtraVez = true; } // De puente a puente
            else if (nuevaPos == 12) { nuevaPos = 6;  tiraOtraVez = true; } // Puente inverso
            else if (nuevaPos == 26) { nuevaPos = 53; tiraOtraVez = true; } // Dados
            else if (nuevaPos == 53) { nuevaPos = 26; tiraOtraVez = true; } // Dados
            else if (nuevaPos == 42) { nuevaPos = 30; tiraOtraVez = false; } // Laberinto
            else if (nuevaPos == 58) { nuevaPos = 1; tiraOtraVez = false; } // Calavera (muerte)
            
            // NUEVAS REGLAS DE CASTIGO
            else if (nuevaPos == 19) { 
                tiraOtraVez = false; 
                castigo = 2; // Posada: 2 turnos sin jugar
            }
            else if (nuevaPos == 52) {
                tiraOtraVez = false;
                castigo = 3; // Cárcel: 3 turnos sin jugar
            }
            else if (nuevaPos == 31) { 
                tiraOtraVez = false; // Pozo (pierdes turno hasta que llegue otro)
            }
            
            // De Oca a Oca...
            else if (nuevaPos == 5)  { nuevaPos = 9;  tiraOtraVez = true; }
            else if (nuevaPos == 9)  { nuevaPos = 14; tiraOtraVez = true; }
            else if (nuevaPos == 14) { nuevaPos = 18; tiraOtraVez = true; }
            else if (nuevaPos == 18) { nuevaPos = 23; tiraOtraVez = true; }
            else if (nuevaPos == 23) { nuevaPos = 27; tiraOtraVez = true; }
            else if (nuevaPos == 27) { nuevaPos = 32; tiraOtraVez = true; }
            else if (nuevaPos == 32) { nuevaPos = 36; tiraOtraVez = true; }
            else if (nuevaPos == 36) { nuevaPos = 41; tiraOtraVez = true; }
            else if (nuevaPos == 41) { nuevaPos = 45; tiraOtraVez = true; }
            else if (nuevaPos == 45) { nuevaPos = 50; tiraOtraVez = true; }
            else if (nuevaPos == 50) { nuevaPos = 54; tiraOtraVez = true; }
            else if (nuevaPos == 54) { nuevaPos = 59; tiraOtraVez = true; } 
            else if (nuevaPos == 59) { nuevaPos = 63; tiraOtraVez = true; } 
            
            // Actualizo la posición Y LOS TURNOS DE CASTIGO en la BD
            PreparedStatement psUp = con.prepareStatement("UPDATE detallespartida SET Casilla = ?, TurnosCastigo = ? WHERE IdJugador = ? AND IdPartida = ?");
            psUp.setInt(1, nuevaPos);
            psUp.setInt(2, castigo); // Aquí guardo los turnos de castigo (0, 2 o 3)
            psUp.setInt(3, idJugador);
            psUp.setInt(4, idPartida);
            psUp.executeUpdate();

            // Compruebo si he ganado (llegar a la 63)
            if (nuevaPos == 63) {
                PreparedStatement psFin = con.prepareStatement("UPDATE partidas SET Estado = 2, IdGanador = ? WHERE IdPartida = ?");
                psFin.setInt(1, idJugador);
                psFin.setInt(2, idPartida);
                psFin.executeUpdate();
            } else {
                // Si no tiro otra vez (oca), le paso el turno al siguiente
                if (!tiraOtraVez) {
                    pasarAlSiguienteJugador(con, idPartida, idJugador);
                }
            }
            con.close();
        } catch (Exception e) { e.printStackTrace(); }
        return dado;
    }

    // Calculo a quién le toca ahora buscando en la lista de jugadores
    private void pasarAlSiguienteJugador(Connection con, int idPartida, int idJugadorActual) throws SQLException {
        List<Integer> jugadores = new ArrayList<>();
        PreparedStatement psList = con.prepareStatement("SELECT IdJugador FROM detallespartida WHERE IdPartida=? ORDER BY IdJugador ASC");
        psList.setInt(1, idPartida);
        ResultSet rsList = psList.executeQuery();
        while(rsList.next()){
            jugadores.add(rsList.getInt("IdJugador"));
        }
        if (jugadores.isEmpty()) return;

        // Busco mi posición y sumo 1
        int miIndice = jugadores.indexOf(idJugadorActual);
        int siguienteIndice = (miIndice + 1) % jugadores.size();
        int idSiguiente = jugadores.get(siguienteIndice);

        // Actualizo el turno en la tabla partidas
        PreparedStatement psTurno = con.prepareStatement("UPDATE partidas SET TurnoDe = ? WHERE IdPartida = ?");
        psTurno.setInt(1, idSiguiente);
        psTurno.setInt(2, idPartida);
        psTurno.executeUpdate();
    }
}