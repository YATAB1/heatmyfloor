
package org.example.domain.models.piece;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 *
 * @author hajar kaddouri
 */
public class TestPiece {
    
    @Test
    void testCreationRectangle() {
        Piece p = new Piece(12, 9);
        assertEquals(12, p.getLongueur(), 0.001);
        assertEquals(9, p.getLargeur(), 0.001);
        assertEquals(4, p.getMurs().size());
    }

    @Test
    void testRedimensionner() {
        Piece p = new Piece(10, 8);
        p.redimensionner(14, 12);
        assertEquals(14, p.getLongueur(), 0.001);
        assertEquals(12, p.getLargeur(), 0.001);
    }

    @Test
    void testCopieSommets() {
        Piece p = new Piece(10, 10);
        var copie = p.getSommets();
        copie.get(0).setX(999);
        // on vérifie que le changement dans la copie n'affecte pas l'original
        assertNotEquals(999, p.getSommets().get(0).getX(), 0.001);
    }

    @Test
    void testContientPoint() {
        Piece p = new Piece(20, 10);
        assertTrue(p.contient(new Point(5, 5)), "Le point (5,5) devrait être dans la pièce");
        assertFalse(p.contient(new Point(25, 5)), "Le point (25,5) ne devrait pas être dans la pièce");
    }

    @Test
    void testConversions() {
        assertEquals(24, Piece.piedsVersPouces(2), 0.001);
        assertEquals(2, Piece.poucesVersPieds(24), 0.001);
        assertEquals(60.96, Piece.poucesVersCm(24), 0.001);
        assertEquals(24, Piece.cmVersPouces(60.96), 0.001);
    }

}
