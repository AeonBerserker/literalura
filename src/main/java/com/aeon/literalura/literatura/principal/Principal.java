package com.aeon.literalura.literatura.principal;

import com.aeon.literalura.literatura.model.*;
import com.aeon.literalura.literatura.repository.AutorRepository;
import com.aeon.literalura.literatura.repository.LibroRepository;
import com.aeon.literalura.literatura.service.ConsumoAPI;
import com.aeon.literalura.literatura.service.ConvierteDatos;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;
@Component
public class Principal {
    private static final String URL_BASE = "https://gutendex.com/books/";
    private final Scanner teclado = new Scanner(System.in);
    private final ConsumoAPI consumoAPI = new ConsumoAPI();
    private final ConvierteDatos conversor = new ConvierteDatos();
    private final LibroRepository libroRepository;
    private final AutorRepository autorRepository;

    public Principal(LibroRepository libroRepository, AutorRepository autorRepository) {
        this.libroRepository = libroRepository;
        this.autorRepository = autorRepository;
    }

    public void muestraMenu() {
        var opcion = -1;

        while (opcion != 0) {
            var menu = """
                
                ╔══════════════════════════════════════════╗
                ║      CATÁLOGO DE LIBROS - LITERALURA     ║
                ╠══════════════════════════════════════════╣
                ║ 1 - Buscar libro por título             ║
                ║ 2 - Listar libros registrados           ║
                ║ 3 - Listar autores registrados          ║
                ║ 4 - Listar autores vivos en un año      ║
                ║ 5 - Listar libros por idioma            ║
                ║ 6 - Top 10 libros más descargados       ║
                ║ 0 - Salir                               ║
                ╚══════════════════════════════════════════╝
                
                Seleccione una opción:
                """;

            System.out.println(menu);

            try {
                opcion = teclado.nextInt();
                teclado.nextLine();

                switch (opcion) {
                    case 1 -> buscarLibroPorTitulo();
                    case 2 -> listarLibrosRegistrados();
                    case 3 -> listarAutoresRegistrados();
                    case 4 -> listarAutoresVivosEnAnio();
                    case 5 -> listarLibrosPorIdioma();
                    case 6 -> top10LibrosMasDescargados();
                    case 0 -> System.out.println("\n¡Gracias por usar LiterAlura! Hasta pronto.");
                    default -> System.out.println("\n❌ Opción inválida. Intente nuevamente.");
                }
            } catch (Exception e) {
                System.out.println("\n❌ Error: Ingrese un número válido.");
                teclado.nextLine();
                opcion = -1;
            }
        }
    }

    private void buscarLibroPorTitulo() {
        System.out.println("\n📖 Ingrese el nombre del libro que desea buscar:");
        var nombreLibro = teclado.nextLine();

        // Verificar si ya existe en la BD
        Optional<Libro> libroExistente = libroRepository.findByTituloIgnoreCase(nombreLibro);
        if (libroExistente.isPresent()) {
            System.out.println("\n⚠️  El libro ya está registrado en la base de datos:");
            System.out.println(libroExistente.get());
            return;
        }

        // Buscar en Gutendex
        var json = consumoAPI.obtenerDatos(URL_BASE + "?search=" + nombreLibro.replace(" ", "%20"));
        var datos = conversor.obtenerDatos(json, DatosRespuesta.class);

        if (datos.resultados().isEmpty()) {
            System.out.println("\n❌ No se encontró el libro en Gutendex.");
            return;
        }

        // Tomar el primer resultado
        DatosLibro datosLibro = datos.resultados().get(0);

        // Validar que tenga autor
        if (datosLibro.autores().isEmpty()) {
            System.out.println("\n⚠️  El libro no tiene autor registrado.");
            return;
        }

        DatosAutor datosAutor = datosLibro.autores().get(0);

        // Buscar o crear autor
        Autor autor = autorRepository.findByNombreIgnoreCase(datosAutor.nombre())
                .orElseGet(() -> {
                    Autor nuevoAutor = new Autor(
                            datosAutor.nombre(),
                            datosAutor.anioNacimiento(),
                            datosAutor.anioMuerte()
                    );
                    return autorRepository.save(nuevoAutor);
                });

        // Crear y guardar libro
        Libro libro = new Libro(
                datosLibro.titulo(),
                datosLibro.idiomas().get(0),
                datosLibro.descargas(),
                autor
        );

        libroRepository.save(libro);
        System.out.println("\n✅ Libro registrado exitosamente:");
        System.out.println(libro);
    }

    private void listarLibrosRegistrados() {
        List<Libro> libros = libroRepository.findAll();

        if (libros.isEmpty()) {
            System.out.println("\n⚠️  No hay libros registrados en la base de datos.");
            return;
        }

        System.out.println("\n📚 LIBROS REGISTRADOS:");
        System.out.println("═".repeat(60));
        libros.forEach(libro -> {
            System.out.println(libro);
            System.out.println("-".repeat(60));
        });
    }

    private void listarAutoresRegistrados() {
        List<Autor> autores = autorRepository.findAll();

        if (autores.isEmpty()) {
            System.out.println("\n⚠️  No hay autores registrados en la base de datos.");
            return;
        }

        System.out.println("\n✍️  AUTORES REGISTRADOS:");
        System.out.println("═".repeat(60));
        autores.forEach(autor -> {
            System.out.println(autor);
            System.out.println("Libros: " + autor.getLibros().size());
            System.out.println("-".repeat(60));
        });
    }

    private void listarAutoresVivosEnAnio() {
        System.out.println("\n📅 Ingrese el año para consultar autores vivos:");
        try {
            var anio = teclado.nextInt();
            teclado.nextLine();

            List<Autor> autores =
                    autorRepository.findByAnioNacimientoLessThanEqualAndAnioMuerteGreaterThanEqual(anio, anio);


            if (autores.isEmpty()) {
                System.out.println("\n⚠️  No se encontraron autores vivos en el año " + anio);
                return;
            }

            System.out.println("\n✍️  AUTORES VIVOS EN " + anio + ":");
            System.out.println("═".repeat(60));
            autores.forEach(autor -> {
                System.out.println(autor);
                System.out.println("-".repeat(60));
            });
        } catch (Exception e) {
            System.out.println("\n❌ Error: Ingrese un año válido.");
            teclado.nextLine();
        }
    }

    private void listarLibrosPorIdioma() {
        var menuIdiomas = """
            
            Seleccione el idioma:
            es - Español
            en - Inglés
            fr - Francés
            pt - Portugués
            """;

        System.out.println(menuIdiomas);
        var idioma = teclado.nextLine();

        List<Libro> libros = libroRepository.findByIdioma(idioma);

        if (libros.isEmpty()) {
            System.out.println("\n⚠️  No hay libros registrados en el idioma seleccionado.");
            return;
        }

        System.out.println("\n📚 LIBROS EN IDIOMA: " + idioma.toUpperCase());
        System.out.println("═".repeat(60));
        libros.forEach(libro -> {
            System.out.println(libro);
            System.out.println("-".repeat(60));
        });
    }

    private void top10LibrosMasDescargados() {
        List<Libro> libros = libroRepository.findTop10ByOrderByDescargasDesc();

        if (libros.isEmpty()) {
            System.out.println("\n⚠️  No hay libros registrados en la base de datos.");
            return;
        }

        System.out.println("\n🏆 TOP 10 LIBROS MÁS DESCARGADOS:");
        System.out.println("═".repeat(60));
        for (int i = 0; i < libros.size(); i++) {
            System.out.println((i + 1) + ". " + libros.get(i));
            System.out.println("-".repeat(60));
        }
    }

}
