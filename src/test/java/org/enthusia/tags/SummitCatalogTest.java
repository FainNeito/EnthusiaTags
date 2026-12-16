package org.enthusia.tags;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class SummitCatalogTest {
 @Test void optInInstallAndUnregister() {
  for(boolean fonts : new boolean[]{true,false}) {
   var registry = new TagRegistry();
   var cosmetics = new java.util.HashMap<String,org.enthusia.tags.cosmetics.CosmeticDefinition>();
   var gates = new java.util.HashMap<String,KothCollection.Bundle>();
   assertTrue(KothCollection.install(registry,java.util.Set.of("kill","death","kill_message","join","quit"),
       cosmetics,gates,fonts,true));
   assertEquals(12,registry.getAll().size());
   assertEquals(12,cosmetics.size());
   for (var bundle: KothCollection.expansion(fonts)) {
    assertSame(bundle.tag(),registry.get(bundle.tag().getId()));
    assertEquals(bundle.effects().isEmpty(),KothCollection.installedTitle(bundle.tag()));
    for (var effect: bundle.effects()) assertSame(bundle,gates.get(effect.getId()));
   }
   KothCollection.unregister(registry);
   assertTrue(registry.getAll().isEmpty());
  }
 }
 @Test void rewards() {
  assertEquals(9,KothCollection.expansion(true).size());
  assertEquals(3,KothCollection.expansion(false).stream().flatMap(b->b.effects().stream()).count());
  assertNull(KothCollection.previewEffect("koth_dominion",0));
  assertNotNull(KothCollection.previewEffect("koth_hillbreaker",0));
 }
}
