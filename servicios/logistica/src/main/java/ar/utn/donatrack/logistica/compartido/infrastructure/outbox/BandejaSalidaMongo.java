package ar.utn.donatrack.logistica.compartido.infrastructure.outbox;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.springframework.data.mongodb.core.query.Criteria.where;

/**
 * Bandeja de salida en la colección {@code outbox_mensajes}. El id es una secuencia propia (el máximo guardado + 1),
 * así ordenar por {@code _id} es ordenar por inserción. Supone una única instancia de Logística, igual que el despacho.
 */
@Repository
public class BandejaSalidaMongo implements BandejaSalida {

    static final String COLECCION = "outbox_mensajes";

    private final MongoTemplate mongo;
    private AtomicLong secuencia;

    public BandejaSalidaMongo(MongoTemplate mongo) {
        this.mongo = mongo;
        mongo.indexOps(COLECCION).ensureIndex(new Index("estado", Sort.Direction.ASC).on("_id", Sort.Direction.ASC));
    }

    @Override
    public synchronized void guardar(MensajeSaliente mensaje) {
        if (mensaje.id() == null) {
            mensaje.asignarId(secuencia().incrementAndGet());
        }
        mongo.save(mensaje, COLECCION);
    }

    @Override
    public List<MensajeSaliente> pendientes(int limite) {
        return mongo.find(Query.query(where("estado").is(EstadoMensaje.PENDIENTE)).with(Sort.by("_id")).limit(limite),
                MensajeSaliente.class, COLECCION);
    }

    @Override
    public long contar(EstadoMensaje estado) {
        return mongo.count(Query.query(where("estado").is(estado)), MensajeSaliente.class, COLECCION);
    }

    private AtomicLong secuencia() {
        if (secuencia == null) {
            MensajeSaliente ultimo = mongo.findOne(new Query().with(Sort.by(Sort.Direction.DESC, "_id")).limit(1),
                    MensajeSaliente.class, COLECCION);
            secuencia = new AtomicLong(ultimo == null ? 0 : ultimo.id());
        }
        return secuencia;
    }
}
