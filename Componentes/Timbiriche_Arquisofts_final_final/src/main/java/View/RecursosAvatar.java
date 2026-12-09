package View;

import ModeloPresentacion.dto.AvatarDTO;
import java.awt.Image;
import java.util.HashMap;
import java.util.Map;
import javax.swing.ImageIcon;

/**
 * Carga las imágenes de los avatares (resources/avatares) y las escala al tamaño que se pida.
 *
 * @author luisb
 */
public final class RecursosAvatar {

    private static final Map<String, ImageIcon> ICONOS = new HashMap<>();

    private RecursosAvatar() { }

    public static ImageIcon icono(AvatarDTO avatar, int tamano) {
        if (avatar == null) {
            avatar = AvatarDTO.TORTUGA;
        }
        String clave = avatar.name() + "-" + tamano;
        ImageIcon icono = ICONOS.get(clave);
        if (icono == null) {
            String ruta = "/avatares/" + avatar.name().toLowerCase() + ".png";
            ImageIcon original = new ImageIcon(RecursosAvatar.class.getResource(ruta));
            icono = new ImageIcon(original.getImage().getScaledInstance(tamano, tamano, Image.SCALE_SMOOTH));
            ICONOS.put(clave, icono);
        }
        return icono;
    }
}
