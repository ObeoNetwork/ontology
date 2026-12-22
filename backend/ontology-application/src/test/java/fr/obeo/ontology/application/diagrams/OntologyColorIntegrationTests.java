/*******************************************************************************
 * Copyright (c) 2026 Obeo.
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *     Obeo - initial API and implementation
 *******************************************************************************/
package fr.obeo.ontology.application.diagrams;

import static org.assertj.core.api.Assertions.assertThat;
import static org.eclipse.sirius.components.trees.tests.TreeEventPayloadConsumer.assertRefreshedTreeThat;

import fr.obeo.ontology.application.AbstractIntegrationTests;
import fr.obeo.ontology.application.identifiers.OntologyProjectIdentifiers;
import fr.obeo.ontology.application.sql.GivenAnOntologyApplicationServer;
import fr.obeo.ontology.services.representations.providers.ViewExplorerTreeDescriptionProvider;
import fr.obeo.ontology.services.representations.providers.ViewRelationsDiagramDescriptionProvider;
import fr.obeo.ontology.services.representations.providers.ViewRelationsOverviewDiagramDescriptionProvider;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.eclipse.sirius.components.collaborative.diagrams.dto.DiagramRefreshedEventPayload;
import org.eclipse.sirius.components.collaborative.dto.CreateRepresentationInput;
import org.eclipse.sirius.components.core.api.IEditingContextSearchService;
import org.eclipse.sirius.components.core.api.IRepresentationDescriptionSearchService;
import org.eclipse.sirius.components.diagrams.RectangularNodeStyle;
import org.eclipse.sirius.components.diagrams.tests.navigation.DiagramNavigator;
import org.eclipse.sirius.components.trees.TreeItem;
import org.eclipse.sirius.components.view.FixedColor;
import org.eclipse.sirius.components.view.diagram.DiagramDescription;
import org.eclipse.sirius.components.view.emf.IViewRepresentationDescriptionSearchService;
import org.eclipse.sirius.web.application.views.explorer.ExplorerEventInput;
import org.eclipse.sirius.web.tests.services.api.IGivenCreatedDiagramSubscription;
import org.eclipse.sirius.web.tests.services.api.IGivenInitialServerState;
import org.eclipse.sirius.web.tests.services.explorer.ExplorerEventSubscriptionRunner;
import org.eclipse.sirius.web.tests.services.representation.RepresentationIdBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import reactor.test.StepVerifier;

/**
 * Checks the colors used by the relations diagrams and the model explorer.
 *
 * @author lfasani
 */
@Transactional
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class OntologyColorIntegrationTests extends AbstractIntegrationTests {

    private static final String CONTEXT_ID = OntologyProjectIdentifiers.ONTOLOGY_PROJECT_EDITING_CONTEXT_ID;

    private static final String LEVEL_1_ID = "c6b74861-97ac-40ff-8d2f-fa679cbd8fab";

    private static final String LEVEL_2_ID = "58979966-b232-496f-9aa9-53a3bcdb6a17";

    private static final String LEVEL_2_TEXT = "#507DA8";

    @Autowired
    private IGivenInitialServerState givenInitialServerState;

    @Autowired
    private IEditingContextSearchService editingContextSearchService;

    @Autowired
    private IRepresentationDescriptionSearchService descriptionSearchService;

    @Autowired
    private IViewRepresentationDescriptionSearchService viewDescriptionSearchService;

    @Autowired
    private IGivenCreatedDiagramSubscription givenCreatedDiagramSubscription;

    @Autowired
    private ExplorerEventSubscriptionRunner explorerEventSubscriptionRunner;

    @BeforeEach
    public void beforeEach() {
        this.givenInitialServerState.initialize();
    }

    @Test
    @GivenAnOntologyApplicationServer
    @DisplayName("Given a level 2 entity, when its relations diagram opens, then its main node uses level 2 colors")
    public void givenLevelTwoEntityWhenItsRelationsDiagramOpensThenItsMainNodeUsesLevelTwoColors() {
        String descriptionId = this.descriptionId(ViewRelationsDiagramDescriptionProvider.RELATIONS_DIAGRAM_NAME);
        var input = new CreateRepresentationInput(UUID.randomUUID(), CONTEXT_ID, descriptionId, LEVEL_2_ID, "Relations");
        StepVerifier.create(this.givenCreatedDiagramSubscription.createAndSubscribe(input).flux().ofType(DiagramRefreshedEventPayload.class))
                .consumeNextWith(payload -> {
                    var node = new DiagramNavigator(payload.diagram()).nodeWithLabel("Entity level 1.1.1").getNode();
                    assertThat(node.getStyle()).isInstanceOfSatisfying(RectangularNodeStyle.class, style -> {
                        assertThat(style.getBackground()).isEqualTo("#E0EBF6");
                        assertThat(style.getBorderColor()).isEqualTo(LEVEL_2_TEXT);
                        assertThat(style.getBorderSize()).isEqualTo(3);
                    });
                    assertThat(node.getInsideLabel().getStyle().getColor()).isEqualTo(LEVEL_2_TEXT);
                })
                .thenCancel()
                .verify(Duration.ofSeconds(10));
    }

    @Test
    @GivenAnOntologyApplicationServer
    @DisplayName("Given both relations diagrams, when their styles are loaded, then inheritance is light and references are dark")
    public void givenRelationsDiagramsWhenStylesAreLoadedThenInheritanceIsLightAndReferencesAreDark() {
        var context = this.editingContextSearchService.findById(CONTEXT_ID).orElseThrow();
        for (String name : List.of(ViewRelationsDiagramDescriptionProvider.RELATIONS_DIAGRAM_NAME, ViewRelationsOverviewDiagramDescriptionProvider.RELATIONS_OVERVIEW_DIAGRAM_NAME)) {
            var diagram = (DiagramDescription) this.viewDescriptionSearchService.findById(context, this.descriptionId(name)).orElseThrow();
            assertThat(diagram.getEdgeDescriptions()).extracting(edge -> edge.getDomainType())
                    .containsExactlyInAnyOrder("entity::Entity", "environment::Reference", "environment::Reference");
            assertThat(diagram.getEdgeDescriptions()).allSatisfy(edge -> {
                String color = "entity::Entity".equals(edge.getDomainType()) ? "#9EA9B1" : "#65747E";
                assertThat(((FixedColor) edge.getStyle().getColor()).getValue()).as(edge.getName()).isEqualTo(color);
                assertThat(edge.getConditionalStyles()).allSatisfy(style -> assertThat(((FixedColor) style.getColor()).getValue()).isEqualTo(color));
            });
        }
    }

    @Test
    @GivenAnOntologyApplicationServer
    @DisplayName("Given an expanded entity hierarchy, when the explorer opens, then only level prefixes use level colors")
    public void givenExpandedHierarchyWhenExplorerOpensThenOnlyLevelPrefixesUseLevelColors() {
        var expanded = List.of("4fa3ca25-a6dc-48f9-a306-8c2a6a9e71ee", OntologyProjectIdentifiers.ONTOLOGY_NAMESPACE_ID,
                OntologyProjectIdentifiers.ONTOLOGY_CORE_ENTITY_ID, LEVEL_1_ID, LEVEL_2_ID);
        var treeId = new RepresentationIdBuilder().buildExplorerRepresentationId(this.descriptionId(ViewExplorerTreeDescriptionProvider.ONTOLOGY_EXPLORER_DESCRIPTION_NAME), expanded, List.of());
        var input = new ExplorerEventInput(UUID.randomUUID(), CONTEXT_ID, treeId);
        StepVerifier.create(this.explorerEventSubscriptionRunner.run(input).flux())
                .consumeNextWith(assertRefreshedTreeThat(tree -> {
                    var namespace = this.findItem(tree.getChildren().getFirst().getChildren(), OntologyProjectIdentifiers.ONTOLOGY_NAMESPACE_ID);
                    var core = this.findItem(namespace.getChildren(), OntologyProjectIdentifiers.ONTOLOGY_CORE_ENTITY_ID);
                    assertThat(core.getLabel().toString()).isEqualTo("Entity Root");
                    var first = this.findItem(core.getChildren(), LEVEL_1_ID);
                    var second = this.findItem(first.getChildren(), LEVEL_2_ID);
                    var third = this.findItem(second.getChildren(), "91689f54-c8ac-4cad-b6cb-2c09d5f97911");
                    this.assertPrefix(first, "[1] ", "#347D72");
                    this.assertPrefix(second, "[2] ", LEVEL_2_TEXT);
                    this.assertPrefix(third, "[3] ", "#8063A6");
                }))
                .thenCancel()
                .verify(Duration.ofSeconds(10));
    }

    private TreeItem findItem(List<TreeItem> items, String id) {
        return items.stream().filter(item -> id.equals(item.getId())).findFirst().orElseThrow();
    }

    private void assertPrefix(TreeItem item, String prefix, String color) {
        var fragments = item.getLabel().styledStringFragments();
        assertThat(fragments).hasSize(2);
        assertThat(fragments.getFirst().text()).isEqualTo(prefix);
        assertThat(fragments.getFirst().styledStringFragmentStyle().getForegroundColor()).isEqualTo(color);
        assertThat(fragments.getFirst().styledStringFragmentStyle().isBold()).isTrue();
        assertThat(fragments.getLast().styledStringFragmentStyle().getForegroundColor()).isNotEqualTo(color);
    }

    private String descriptionId(String label) {
        var context = this.editingContextSearchService.findById(CONTEXT_ID).orElseThrow();
        return this.descriptionSearchService.findAll(context).values().stream()
                .filter(description -> label.equals(description.getLabel()))
                .findFirst().orElseThrow().getId();
    }
}
