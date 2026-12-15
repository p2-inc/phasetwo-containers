package io.phasetwo.containers.stats;

import com.google.auto.service.AutoService;
import com.google.common.collect.Maps;
import io.phasetwo.containers.Version;
import io.phasetwo.service.model.OrganizationProvider;
import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.MultivaluedMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import org.jboss.logging.Logger;
import org.keycloak.Config.Scope;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.models.utils.KeycloakModelUtils;
import org.keycloak.provider.ServerInfoAwareProviderFactory;

@AutoService(VersionProviderFactory.class)
public class PhaseTwoVersionProvider
    implements VersionProvider, VersionProviderFactory, ServerInfoAwareProviderFactory {

  private static final Logger log = Logger.getLogger(PhaseTwoVersionProvider.class);

  public static final String PROVIDER_ID = "phasetwo-version";

  @Override
  public String getId() {
    return PROVIDER_ID;
  }

  @Override
  public VersionProvider create(KeycloakSession session) {
    return this;
  }

  @Override
  public String printBanner() {
    return Banner.getBanner();
  }

  // Set as a plain runtime ENV var (not baked in at compile time via
  // fizzed-versionizer like COMMIT/TIMESTAMP) because it's only known to CI
  // after the image build starts (see release.yml's VERSION_TAG). Only the
  // release pipeline passes BUILD_TAG through; PR/verify builds and any
  // non-Docker run (local `mvn`, tests) never set it, so they report
  // "untagged" instead of a stale or misleading version string.
  private static final String UNTAGGED = "untagged";

  @Override
  public Map<String, String> getVersion() {
    Map<String, String> v = Maps.newHashMap();
    v.put("version", org.keycloak.common.Version.VERSION);
    v.put("vendor", Version.getVendor());
    v.put("commit", Version.getCommit());
    v.put("timestamp", Version.getTimestamp());
    v.put("buildTag", System.getenv().getOrDefault("BUILD_TAG", UNTAGGED));
    return v;
  }

  @Override
  public Map<String, String> getOperationalInfo() {
    return getVersion();
  }

  @Override
  public void init(Scope config) {
    System.err.println(printBanner());
  }

  @Override
  public void postInit(KeycloakSessionFactory factory) {
    try {
      final MultivaluedMap<String, Object> info =
          new MultivaluedHashMap<String, Object>(getVersion());
      KeycloakModelUtils.runJobInTransaction(
          factory,
          s -> {
            OrganizationProvider o = s.getProvider(OrganizationProvider.class);
            AtomicLong clients = new AtomicLong(0l);
            AtomicLong idps = new AtomicLong(0l);
            AtomicLong orgs = new AtomicLong(0l);
            AtomicLong realms = new AtomicLong(0l);
            AtomicLong users = new AtomicLong(0l);
            try {
              s.realms()
                  .getRealmsStream()
                  .forEach(
                      r -> {
                        realms.getAndIncrement();
                        s.getContext().setRealm(r);
                        clients.getAndAdd(s.clients().getClientsCount(r));
                        idps.getAndAdd(s.identityProviders().count());
                        orgs.getAndAdd(o.getOrganizationsCount(r, null, null));
                        users.getAndAdd(s.users().getUsersCount(r));
                      });
            } catch (Exception e) {
              // Loading a realm into the cache throws for a realm Keycloak can't load (e.g. one a
              // failed import left without its default role), so the counts stop there. Log it
              // with its stack trace through the JSON logger rather than printStackTrace, which
              // reaches the log store one line at a time.
              log.warnf(
                  e,
                  "Counting realms for the version stats stopped after %d realm(s): %s",
                  realms.get(),
                  e.getMessage());
            }
            info.add("num_clients", clients.get());
            info.add("num_idps", idps.get());
            info.add("num_orgs", orgs.get());
            info.add("num_realms", realms.get());
            info.add("num_users", users.get());
          });
      Stats.collect(info);
    } catch (Exception e) {
      log.warn("Could not collect the version stats", e);
    }
  }

  @Override
  public void close() {}
}
