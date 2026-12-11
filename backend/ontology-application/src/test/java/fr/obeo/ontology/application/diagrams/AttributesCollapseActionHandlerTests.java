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

import fr.obeo.ontology.services.representations.diagrams.handlers.ExpandCollapseActionHandler;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.eclipse.sirius.components.collaborative.diagrams.DiagramContext;
import org.eclipse.sirius.components.core.api.IEditingContext;
import org.eclipse.sirius.components.diagrams.CollapsingState;
import org.eclipse.sirius.components.diagrams.Diagram;
import org.eclipse.sirius.components.diagrams.DiagramStyle;
import org.eclipse.sirius.components.diagrams.FreeFormLayoutStrategy;
import org.eclipse.sirius.components.diagrams.IconLabelNodeStyle;
import org.eclipse.sirius.components.diagrams.Node;
import org.eclipse.sirius.components.diagrams.NodeType;
import org.eclipse.sirius.components.diagrams.ViewModifier;
import org.eclipse.sirius.components.diagrams.components.BorderNodePosition;
import org.eclipse.sirius.components.diagrams.events.UpdateCollapsingStateEvent;
import org.eclipse.sirius.components.representations.Success;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

/**
 * Regression tests for toggling a nested Attributes compartment instead of its entity.
 *
 * @author lfasani
 */
@SpringJUnitConfig(classes = ExpandCollapseActionHandler.class)
public class AttributesCollapseActionHandlerTests {

    private static final String ACTION_ID = "expand-collapse-action-id";

    @Autowired
    private ExpandCollapseActionHandler actionHandler;

    @ParameterizedTest
    @EnumSource(value = CollapsingState.class, names = { "COLLAPSED", "EXPANDED" })
    @DisplayName("Given a nested Attributes compartment, when toggled, then only its collapse state is updated")
    public void givenNestedAttributesCompartmentWhenToggledThenOnlyItsCollapseStateIsUpdated(CollapsingState state) {
        var attributes = this.node(state);
        var inheritedReferences = this.node(CollapsingState.EXPANDED);
        var entity = Node.newNode(this.node(CollapsingState.EXPANDED)).childNodes(List.of(attributes, inheritedReferences)).build();
        var diagram = Diagram.newDiagram(UUID.randomUUID().toString())
                .descriptionId("diagram-description")
                .targetObjectId("entity")
                .nodes(List.of(entity))
                .edges(List.of())
                .style(DiagramStyle.newDiagramStyle().background("white").build())
                .build();
        var context = new DiagramContext(diagram);
        IEditingContext editingContext = () -> "editing-context";
        var expectedState = state == CollapsingState.COLLAPSED ? CollapsingState.EXPANDED : CollapsingState.COLLAPSED;

        assertThat(this.actionHandler.canHandle(editingContext, context, attributes, ACTION_ID)).isTrue();
        assertThat(this.actionHandler.handle(editingContext, context, attributes, ACTION_ID)).isInstanceOf(Success.class);
        assertThat(context.diagramEvents()).containsExactly(new UpdateCollapsingStateEvent(attributes.getId(), expectedState));
    }

    private Node node(CollapsingState state) {
        return Node.newNode(UUID.randomUUID().toString())
                .type(NodeType.NODE_ICON_LABEL)
                .descriptionId("node-description")
                .targetObjectId("entity")
                .targetObjectKind("entity::Entity")
                .targetObjectLabel("Entity")
                .initialBorderNodePosition(BorderNodePosition.NONE)
                .modifiers(Set.of())
                .state(ViewModifier.Normal)
                .collapsingState(state)
                .style(IconLabelNodeStyle.newIconLabelNodeStyle().background("transparent").childrenLayoutStrategy(new FreeFormLayoutStrategy()).build())
                .childNodes(List.of())
                .borderNodes(List.of())
                .customizedStyleProperties(Set.of())
                .decorators(List.of())
                .build();
    }
}
