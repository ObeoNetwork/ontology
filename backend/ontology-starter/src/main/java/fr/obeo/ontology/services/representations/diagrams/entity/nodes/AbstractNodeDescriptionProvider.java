/*******************************************************************************
 * Copyright (c) 2025, 2026 Obeo.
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
package fr.obeo.ontology.services.representations.diagrams.entity.nodes;

import fr.obeo.ontology.services.representations.diagrams.AbstractDescriptionProvider;
import fr.obeo.ontology.services.representations.providers.ViewOntologyPaletteFactory;

import org.eclipse.sirius.components.view.builder.generated.diagram.DiagramBuilders;
import org.eclipse.sirius.components.view.builder.generated.view.ChangeContextBuilder;
import org.eclipse.sirius.components.view.builder.providers.IColorProvider;
import org.eclipse.sirius.components.view.builder.providers.INodeDescriptionProvider;
import org.eclipse.sirius.components.view.diagram.EdgeTool;
import org.eclipse.sirius.components.view.diagram.NodeDescription;
import org.eclipse.sirius.components.view.diagram.NodePalette;
import org.eclipse.sirius.components.view.diagram.UserResizableDirection;

/**
 * Abstract class for Node Description Providers.
 *
 * @author lfasani
 */
public abstract class AbstractNodeDescriptionProvider extends AbstractDescriptionProvider implements INodeDescriptionProvider {

    public static final int DEFAULT_NODE_HEIGHT = 40;

    public static final int DEFAULT_NODE_WIDTH = 400;

    public static final int BORDER_NODE_SIZE = 20;

    protected NodePalette createEntityNodePalette(int level) {
        return new DiagramBuilders().newNodePalette()
                .labelEditTool(new DiagramBuilders().newLabelEditTool()
                        .name("Label Edit Tool " + level)
                        .body(new ChangeContextBuilder()
                                .expression("aql:self.defaultEditLabel(newLabel)")
                                .build())
                        .build())
                .deleteTool(new DiagramBuilders().newDeleteTool()
                        .body(new ChangeContextBuilder()
                                .expression("aql:self.deleteEntity()")
                                .build())
                        .build())
                .nodeTools(new DiagramBuilders().newNodeTool()
                        .name("New Sub Entity")
                        .body(new ChangeContextBuilder()
                                .expression("aql:self.createSubEntity('New Entity')")
                                .build())
                        .build())
                .build();
    }

    protected NodeDescription createBorderNodeDescription(int level, IColorProvider colorProvider) {
        var ringStyle = new DiagramBuilders().newRectangularNodeStyleDescription()
                .background(colorProvider.getColor(BACKGROUND_COLOR))
                .borderColor(colorProvider.getColor(ViewOntologyPaletteFactory.LINK_LIGHT))
                .borderRadius(BORDER_NODE_SIZE / 2)
                .borderSize(3)
                .build();

        return new DiagramBuilders().newNodeDescription()
                .name("BorderNodeLevel" + level)
                .domainType(ENTITY_ENTITY)
                .semanticCandidatesExpression(AQL_SELF)
                .style(ringStyle)
                .defaultHeightExpression(String.valueOf(BORDER_NODE_SIZE))
                .defaultWidthExpression(String.valueOf(BORDER_NODE_SIZE))
                .keepAspectRatio(true)
                .userResizable(UserResizableDirection.NONE)
                .build();
    }

    protected EdgeTool createEdgeTool(NodeDescription targetNodeDescription) {
        return new DiagramBuilders().newEdgeTool()
                .targetElementDescriptions(targetNodeDescription)
                .body(new ChangeContextBuilder()
                        .expression("aql:semanticEdgeSource.createSubEntity('New Entity')")
                        .build())
                .build();
    }

}
