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
package fr.obeo.ontology.services.representations.diagrams.entity.nodes;

import fr.obeo.ontology.services.representations.providers.ViewOntologyPaletteFactory;

import java.util.Objects;

import org.eclipse.sirius.components.view.builder.IViewDiagramElementFinder;
import org.eclipse.sirius.components.view.builder.generated.diagram.DiagramBuilders;
import org.eclipse.sirius.components.view.builder.generated.view.ChangeContextBuilder;
import org.eclipse.sirius.components.view.builder.providers.IColorProvider;
import org.eclipse.sirius.components.view.diagram.DiagramDescription;
import org.eclipse.sirius.components.view.diagram.HeaderSeparatorDisplayMode;
import org.eclipse.sirius.components.view.diagram.InsideLabelDescription;
import org.eclipse.sirius.components.view.diagram.NodeDescription;
import org.eclipse.sirius.components.view.diagram.RectangularNodeStyleDescription;

/**
 * Used to create the container node for level>0.
 *
 * @author lfasani
 */
public class LevelContainerEntityNodeDescriptionProvider extends AbstractNodeDescriptionProvider {
    public static final String CONTAINER_NODE_LEVEL_NAME = "ContainerNodeLevel";

    public static final String ENTITY_NODE_LEVEL_NAME = "EntityNodeLevel";
    private final IColorProvider colorProvider;

    private final int level;

    public LevelContainerEntityNodeDescriptionProvider(int level, IColorProvider colorProvider) {
        this.level = level;
        this.colorProvider = Objects.requireNonNull(colorProvider);
    }

    @Override
    public NodeDescription create() {
        RectangularNodeStyleDescription rectangularNodeStyleDescription = new DiagramBuilders().newRectangularNodeStyleDescription()
                .background(this.colorProvider.getColor(ViewOntologyPaletteFactory.LEVEL_CONTAINER_BACKGROUND))
                .borderColor(this.colorProvider.getColor(ViewOntologyPaletteFactory.LEVEL_CONTAINER_STROKE))
                .borderSize(3)
                .childrenLayoutStrategy(new DiagramBuilders().newFreeFormLayoutStrategyDescription()
                        .build())
                .build();

        InsideLabelDescription insideLabelDescription = new DiagramBuilders().newInsideLabelDescription()
                .labelExpression("Level " + this.level)
                .style(new DiagramBuilders().newInsideLabelStyle()
                        .labelColor(this.colorProvider.getColor(ViewOntologyPaletteFactory.LEVEL_CONTAINER_TEXT))
                        .withHeader(true)
                        .headerSeparatorDisplayMode(HeaderSeparatorDisplayMode.ALWAYS)
                        .borderSize(0)
                        .build())
                .build();

        return new DiagramBuilders().newNodeDescription()
                .name(CONTAINER_NODE_LEVEL_NAME + this.level)
                .domainType(ENTITY_ENTITY)
                .semanticCandidatesExpression("aql:self")
                .style(rectangularNodeStyleDescription)
                .insideLabel(insideLabelDescription)
                .childrenDescriptions(this.createEntityNodeDescription())
                .build();
    }

    private NodeDescription createEntityNodeDescription() {
        var colors = ViewOntologyPaletteFactory.ENTITY_COLORS.get(this.level);
        NodeDescription borderNodeDescription = this.createBorderNodeDescription(this.level, this.colorProvider);
        RectangularNodeStyleDescription rectangularNodeStyleDescription = new DiagramBuilders().newRectangularNodeStyleDescription()
                .background(this.colorProvider.getColor(colors.background()))
                .borderColor(this.colorProvider.getColor(colors.stroke()))
                .childrenLayoutStrategy(new DiagramBuilders().newFreeFormLayoutStrategyDescription()
                        .onWestAtCreationBorderNodes(borderNodeDescription)
                        .build())
                .build();

        InsideLabelDescription insideLabelDescription = new DiagramBuilders().newInsideLabelDescription()
                .labelExpression("aql:self.name")
                .style(new DiagramBuilders().newInsideLabelStyle()
                        .labelColor(this.colorProvider.getColor(colors.text()))
                        .borderSize(0)
                        .build())
                .build();

        return new DiagramBuilders().newNodeDescription()
                .name(ENTITY_NODE_LEVEL_NAME + this.level)
                .domainType(ENTITY_ENTITY)
                .semanticCandidatesExpression(String.format("aql:self.getEntitiesOfLevel(%s)", this.level))
                .style(rectangularNodeStyleDescription)
                .borderNodesDescriptions(borderNodeDescription)
                .insideLabel(insideLabelDescription)
                .defaultWidthExpression(String.valueOf(DEFAULT_NODE_WIDTH))
                .defaultHeightExpression(String.valueOf(DEFAULT_NODE_HEIGHT))
                .palette(this.createEntityNodePalette(this.level))
                .build();
    }

    @Override
    public void link(DiagramDescription diagramDescription, IViewDiagramElementFinder cache) {
        cache.getNodeDescription(CONTAINER_NODE_LEVEL_NAME + this.level).ifPresent(containerNodeDescription -> {
            if (this.level < NB_LEVEL) {
                containerNodeDescription.getChildrenDescriptions().get(0).getEdgeTools()
                        .add(this.createEdgeTool(cache.getNodeDescription(CONTAINER_NODE_LEVEL_NAME + (this.level + 1)).get()));
            }

            diagramDescription.getNodeDescriptions().add(containerNodeDescription);

            NodeDescription[] nodeDescriptionOfOtherContainer = cache.getNodeDescriptions().stream()
                    .filter(nodeDescription -> !(CONTAINER_NODE_LEVEL_NAME + this.level).equals(nodeDescription.getName()))
                    .flatMap(nodeDescription -> nodeDescription.getChildrenDescriptions().stream())
                    .toList()
                    .toArray(NodeDescription[]::new);

            containerNodeDescription.setPalette(new DiagramBuilders().newNodePalette()
                    .dropNodeTool(new DiagramBuilders().newDropNodeTool()
                            .name("DropEntityNodeTool" + this.level)
                            .acceptedNodeTypes(nodeDescriptionOfOtherContainer)
                            .body(new ChangeContextBuilder()
                                    .expression("aql:droppedElements.dropEntityInContainer(targetNode,diagramContext)")
                                    .build())
                            .build())
                    .build());

            // Allow dragging entity node to other entity node
            NodeDescription[] allNodeDescriptions = cache.getNodeDescriptions().stream()
                    .filter(nodeDescription -> nodeDescription.getName().startsWith(CONTAINER_NODE_LEVEL_NAME))
                    .map(nodeDescription -> nodeDescription.getChildrenDescriptions().get(0))
                    .toList()
                    .toArray(NodeDescription[]::new);

            containerNodeDescription.getChildrenDescriptions().get(0).getPalette().setDropNodeTool(
                    new DiagramBuilders().newDropNodeTool()
                            .name("DropEntityInEntityNodeTool" + this.level)
                            .acceptedNodeTypes(allNodeDescriptions)
                            .body(new ChangeContextBuilder()
                                    .expression("aql:droppedElements.dropEntityInEntity(editingContext, targetNode,diagramContext)")
                                    .build())
                            .build());
        });
    }
}
