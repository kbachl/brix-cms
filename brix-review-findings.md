# Brix Review-Befunde

Die 11 verbleibenden Befunde aus dem vorliegenden Review sind mit eindeutigen, stabilen IDs von `BRIX-REV-005` bis `BRIX-REV-015` versehen. Die IDs folgen der ursprünglichen Reihenfolge und bleiben bei einer späteren Änderung der Priorität erhalten. BRIX-REV-008, BRIX-REV-009, BRIX-REV-011 und BRIX-REV-012 sind behoben. BRIX-REV-010 und BRIX-REV-013 sind für den angegebenen Einsatz nicht relevant; die übrigen 5 Befunde sind offen.

## Prüfstand und Umfang

Laut vorliegendem Review enthält der geprüfte Projektstand trotz erfolgreicher Tests konkrete Datenverlust-, Berechtigungs- und Funktionsfehler. `mvn -o -pl '!brix-demo' clean test` bestand mit 164 Tests; beide JavaScript-Prüfungen bestanden ebenfalls. Ausgenommen waren brix-demo und die Produktionsbewertung des Cluster-PoC; vollständige Browser-, Last- und ModeShape-Laufzeittests wurden nicht durchgeführt.

Die folgenden Beschreibungen, Reproduktionsangaben und Zeilennummern stammen aus diesem Review. Spätere Behebungen und deren Tests sind beim jeweiligen Befund vermerkt. Dateipfade sind relativ zum Projektverzeichnis angegeben.

## BRIX-REV-005 — [P2] Vergleiche beim Klonen vollständige Pfadsegmente

**Fundstelle:** `brix-core/src/main/java/org/brixcms/jcr/JcrUtil.java:130-134`

Werden beispielsweise die Geschwister `/page` und `/page2` für einen Prototyp ausgewählt, entfernt der Präfixvergleich `/page2` fälschlich als Nachfahren; im Ziel fehlt anschließend dessen gesamter Inhalt. Dies wurde reproduziert. Derselbe Vergleich in `checkReferenceValue()` übersieht außerdem Referenzen von `/page` auf `/page2`. Verwende in beiden Fällen echte Pfadverwandtschaft statt eines beliebigen String-Präfixes.

## BRIX-REV-006 — [P2] Bewahre beim Überschreiben die Identität der Ressource

**Fundstelle:** `brix-core/src/main/java/org/brixcms/plugin/site/resource/admin/UploadResourcesPanel.java:80-82`

Wird eine hochgeladene Ressource bereits durch eine JCR-Referenz verwendet, entfernt dieser Zweig deren Knoten und erzeugt anschließend einen neuen. Dadurch verweigert JCR das Speichern mit einer `ReferentialIntegrityException`; die angebotene Überschreiben-Funktion funktioniert für referenzierte Ressourcen nicht. Der Fehler wurde mit Jackrabbit reproduziert. Aktualisiere Daten und Metadaten des bestehenden Ressourcenknotens, statt seine Identität zu ersetzen.

## BRIX-REV-007 — [P2] Benachrichtige Listener über neu registrierte Erweiterungen

**Fundstelle:** `brix-core/src/main/java/org/brixcms/registry/ExtensionPointRegistry.java:132-133`

`register()` fügt die Erweiterung hinzu, ruft aber niemals `Listener.registered()` auf. Nach dem ersten Cache-Aufbau bleiben deshalb später registrierte Plugins in `Brix` und `SitePlugin` unsichtbar. Reproduziert: Die Registry enthält einen neuen `SiteNodePlugin`, während `SitePlugin.getNodePlugins()` weiterhin den alten Stand liefert. Löse nach dem Einfügen die Registrierungsbenachrichtigung aus; die Cache-Tests verdecken dies durch eine eigene Registry mit manuell ausgelösten Events.

## BRIX-REV-008 — [P2] Veröffentliche die Plugin-Caches als vollständigen Zustand

**Status:** Behoben. Liste und ID-Zuordnung werden als gemeinsamer, unveränderlicher `PluginCache` vollständig aufgebaut und anschließend über eine einzige volatile Referenz veröffentlicht. Beide Zugriffe verwenden denselben Cache-Zustand; ein fehlgeschlagener Aufbau veröffentlicht keinen Teilzustand.

**Verifikation:** Drei Tests in `brix-core/src/test/java/org/brixcms/BrixPluginCacheTest.java` prüfen parallelen Erstzugriff, Wiederholung nach einem fehlgeschlagenen Aufbau sowie Reihenfolge, erste Übereinstimmung bei gleichen IDs und das bisherige Lookup-Verhalten. Die beiden Fehlerszenarien scheiterten vor der Korrektur mit einer `NullPointerException`. `mvn -o -pl brix-core -am test` besteht nach der Korrektur einschließlich der drei neuen Tests.

**Fundstelle:** `brix-core/src/main/java/org/brixcms/Brix.java:487-494`

Bei parallelem erstmaligem Zugriff wird `pluginCache` bereits sichtbar, während `pluginByIdCache` noch aufgebaut wird. Ein zweiter Thread überspringt dadurch die Initialisierung und erhält aus `getPluginById()` weiterhin `null`; `getPlugin()` wirft anschließend eine `NullPointerException`. Dieser Ablauf wurde deterministisch reproduziert. Veröffentliche Liste und ID-Zuordnung gemeinsam nach vollständiger Initialisierung, wie bereits im `SitePlugin`-Cache.

## BRIX-REV-009 — [P2] Erhalte sämtliche Werte mehrwertiger Referenzparameter

**Status:** Behoben. `Reference.load()` und `QueryParametersTab.storeToPageParameters()` übernehmen benannte Parameter mit `add()` statt `set()`, damit verschiedene Werte desselben Namens erhalten bleiben.

**Verifikation:** Neue Regressionstests in `ReferenceLoadTest` und `QueryParametersTabTest` prüfen wiederholtes Laden einschließlich doppelter und leerer Werte sowie das Hinzufügen von Parametern über das Ajax-Formular. Indizierte Parameter bleiben in beiden Abläufen erhalten. Beide Tests reproduzierten den Werteverlust vor der Korrektur. `mvn -o -pl brix-core -am test` besteht nach der Korrektur mit 165 Tests.

**Fundstelle:** `brix-core/src/main/java/org/brixcms/web/reference/Reference.java:95-99`

Enthält eine gespeicherte Referenz mehrere Werte desselben Parameters, etwa `filter=red&filter=blue`, überschreibt `set()` bei jeder Iteration den vorherigen Wert. Nach dem Laden bleibt reproduzierbar nur `blue` übrig, obwohl `save()` beide Werte persistiert. Verwende `add()`; derselbe Verlust tritt auch in `QueryParametersTab.storeToPageParameters()` auf und muss dort ebenfalls behoben werden.

## BRIX-REV-010 — [P2] Behalte das Mount-Präfix beim Kürzen von Index-URLs

**Status:** Für den angegebenen Einsatz nicht relevant: Das CMS wird laut Nutzer immer am Root eingebunden. Keine Codeänderung.

**Fundstelle:** `brix-core/src/main/java/org/brixcms/config/PrefixUriMapper.java:70-74`

Bei einem Mount-Präfix wie `/cms` wird für `/docs/index.brix` zunächst korrekt `/cms/docs/index.brix` aufgebaut, anschließend aber durch den gekürzten ursprünglichen Knotenpfad ersetzt. Das Ergebnis ist reproduzierbar `/docs` statt `/cms/docs`; generierte Links verlassen damit den CMS-Mount. Entferne den Indexnamen vom bereits zusammengesetzten `uriPath`.

## BRIX-REV-011 — [P2] Dekodiere Pfadparameter ohne Formularkodierungsregeln

**Status:** Behoben. Indizierte Parameter werden mit Wickets Pfad-Dekodierung eingelesen und mit dessen Pfad-Kodierung in Links geschrieben. Pluszeichen bleiben erhalten, Leerzeichen werden als `%20` kodiert. Die Verarbeitung benannter Queryparameter bleibt unverändert. Bestehende Pfadparameter mit einem unkodierten `+` werden nun als echtes Plus gelesen; für Leerzeichen ist `%20` erforderlich.

**Verifikation:** Zwei neue Tests in `BrixRequestMapperTest` prüfen eingehende URLs und den Weg von generierten Links zurück zu Parametern, einschließlich Pluszeichen, Leerzeichen, Umlauten, Prozentzeichen, kodierten Schrägstrichen und mehrwertigen Queryparametern. Beide Tests scheiterten vor der Korrektur. `mvn -o -pl brix-plugin-menu -am test` besteht nach den Korrekturen für 011 und 012 mit 168 Tests.

**Fundstelle:** `brix-core/src/main/java/org/brixcms/web/BrixRequestMapper.java:313-315`

Ein indizierter Parameter mit einem Pluszeichen wird verändert: `/secure/a%2Bb` ergibt reproduzierbar `a b` statt `a+b`. `URLDecoder` behandelt Pluszeichen als Leerzeichen, obwohl dies für URL-Pfadsegmente nicht gilt. Verwende die segmentweise URL-Dekodierung von Wicket beziehungsweise dessen bereits dekodierte Segmente, damit generierte Parameter unverändert zurückgelesen werden.

## BRIX-REV-012 — [P2] Behandle leere Menüs vor dem Zugriff auf Listenelemente

**Status:** Behoben. Der Full-Tree-Renderer gibt für ein Menü ohne Einträge ein leeres `<ul>` mit der konfigurierten CSS-Klasse aus und beendet die Verarbeitung vor dem Zugriff auf Listenelemente.

**Verifikation:** `MenuRendererTest` rendert ein gespeichertes leeres Menü mit WicketTester. Vor der Korrektur scheiterte das Rendern mit einer `IndexOutOfBoundsException`; danach wird `<ul class="navigation"></ul>` ausgegeben. `mvn -o -pl brix-plugin-menu -am test` besteht mit 168 Tests.

**Fundstelle:** `brix-plugin-menu/src/main/java/org/brixcms/plugin/menu/tile/fulltree/MenuRenderer.java:69-71`

Ein gespeichertes Menü ohne Einträge ist zulässig, etwa direkt nach dem Anlegen oder nach dem Entfernen des letzten Eintrags. Der Full-Tree-Renderer greift trotzdem auf Element 0 zu und wirft reproduzierbar eine `IndexOutOfBoundsException`; jede Seite mit diesem Menü kann dadurch nicht mehr gerendert werden. Gib bei einer leeren Liste ein leeres Menü aus, bevor erster und letzter Eintrag bestimmt werden.

## BRIX-REV-013 — [P2] Prüfe Sichtbarkeitsrechte auch für oberste Menüeinträge

**Status:** Vom Nutzer als im praktischen Einsatz nicht relevant eingestuft. Keine Codeänderung.

**Fundstelle:** `brix-plugin-menu/src/main/java/org/brixcms/plugin/menu/tile/fulltree/MenuRenderer.java:72-74`

Verweist ein Menüeintrag der obersten Ebene auf einen für den Besucher gesperrten Knoten, werden dessen Titel und Zieladresse trotzdem ausgegeben. Anders als bei untergeordneten Einträgen und im Subtree-Renderer fehlt hier die Prüfung mit `canViewNode(..., PRESENTATION)`. Wende dieselbe Filterung auch auf die oberste Ebene an, damit die Darstellung keine gesperrten Navigationsziele offenlegt.

## BRIX-REV-014 — [P2] Erkenne versionierbare Knoten über ihren JCR-Knotentyp

**Fundstelle:** `brix-wrapper/src/main/java/org/brixcms/jcr/api/wrapper/NodeWrapper.java:536-541`

Ein normaler Knoten mit `mix:versionable` implementiert nicht `javax.jcr.version.Version`; dieses Interface beschreibt gespeicherte Versionen. Deshalb liefern `checkin()` und das entsprechend implementierte `checkout()` für versionierbare Inhalte wirkungslos zurück. Reproduziert: Check-in erzeugt keine Version, Checkout lässt einen eingecheckten Knoten gesperrt. Prüfe den Knotentyp statt `instanceof Version`, auch im Jackrabbit-Handler; die gemeinsame Wrapper-Korrektur muss gemäß [AGENTS.md:26](AGENTS.md#L26) beide JCR-Backends unterstützen.

## BRIX-REV-015 — [P2] Übernimm das HTTPS-Schema in generierte WebDAV-Links

**Fundstelle:** `brix-plugin-webdavurl/src/main/java/org/brixcms/plugin/webdavurl/WebdavUrlPanel.java:54-58`

Wird die Administration über HTTPS aufgerufen, erzeugt diese Methode trotzdem beispielsweise `http://host:443/webdav/...`. Der Browser beziehungsweise WebDAV-Client spricht damit unverschlüsseltes HTTP auf einem TLS-Port, wodurch beide angebotenen Links fehlschlagen. Übernimm das Request-Schema und berücksichtige dessen Standardport statt fest `http://` und Port 80 zu verwenden.
