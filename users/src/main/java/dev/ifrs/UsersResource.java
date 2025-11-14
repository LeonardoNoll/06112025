package dev.ifrs;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.faulttolerance.Fallback;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.jwt.Claims;
import org.eclipse.microprofile.metrics.MetricUnits;
import org.eclipse.microprofile.metrics.annotation.Counted;
import org.eclipse.microprofile.metrics.annotation.Gauge;

import dev.ifrs.model.User;
import io.quarkus.hibernate.reactive.panache.common.WithTransaction;
import io.quarkus.logging.Log;
import io.smallrye.jwt.build.Jwt;
import io.smallrye.mutiny.Uni;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/users")
public class UsersResource {

    private static final String ISSUER = "users-issuer";
    private Integer currentUsers = 0;
    @ConfigProperty(name = "app.mensagem.boasvindas", defaultValue = "")
    String boasvindas;

    @GET
    @Path("hello")
    @Produces(MediaType.TEXT_PLAIN)
    public String helloMessage() {
        return this.boasvindas;
    }

    @POST
    @Path("/jwt")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.TEXT_PLAIN)
    public String getToken(User user) {
        return Jwt.issuer(ISSUER)
                .upn(user.getEmail())
                .groups(new HashSet<>(Arrays.asList("User", "Admin")))
                .claim(Claims.nickname, user.getName())
                .sign();
    }

    @POST
    @Path("/create")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @WithTransaction
    public Uni<User> createUser(User user) {
        Log.info("Creating user: " + user.getName() + " with email: " + user.getEmail());
        return user.persistAndFlush();
    }

    @GET
    @Path("/list")
    @Counted(name = "contador", description = "descricao boa")
    @Retry(maxRetries = 3, delay = 2000)
    @Produces(MediaType.APPLICATION_JSON)
    @Fallback(fallbackMethod = "listRecover")
    @WithTransaction
    public Uni<List<User>> listUser() {
        return User.findAll().list();
    }

    public String listRecover() {
        return "Não conseguimos recuperar a lista";
    }

    @POST
    @Path("/update")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @WithTransaction
    public Uni<User> updateUser(User user) {
        return User.<User>findById(user.id)
                .onItem().ifNotNull()
                .call(item -> {
                    item.setName(user.getName());
                    item.setEmail(user.getEmail());
                    return item.persistAndFlush();
                });
    }

    @POST
    @Path("/delete")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @WithTransaction
    public Uni<User> deleteUser(User user) {
        return User.<User>findById(user.id)
                .onItem().ifNotNull()
                .call(item -> {
                    return item.delete();
                });
    }

    @Gauge(name = "currentUsers", description = "Meus usuários", unit = MetricUnits.NONE)
    public Integer currentUsers() {
        return this.currentUsers;
    }
}
