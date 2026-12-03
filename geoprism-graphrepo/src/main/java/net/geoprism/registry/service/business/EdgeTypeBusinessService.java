/**
 * Copyright (c) 2023 TerraFrame, Inc. All rights reserved.
 *
 * This file is part of Geoprism(tm).
 *
 * Geoprism(tm) is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * Geoprism(tm) is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with Geoprism(tm).  If not, see <http://www.gnu.org/licenses/>.
 */
package net.geoprism.registry.service.business;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.apache.commons.lang3.ArrayUtils;
import org.commongeoregistry.adapter.metadata.GraphTypeDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.runwaysdk.dataaccess.ProgrammingErrorException;

import net.geoprism.graph.GraphTypeReference;
import net.geoprism.registry.graph.DirectedAcyclicGraphType;
import net.geoprism.registry.graph.UndirectedGraphType;
import net.geoprism.registry.model.EdgeType;
import net.geoprism.registry.model.ServerHierarchyType;
import net.geoprism.registry.view.TypeClass;
import net.geoprism.registry.view.TypeInfo;

@Service
public class EdgeTypeBusinessService implements EdgeTypeBusinessServiceIF
{
  @Autowired
  private DirectedAcyclicGraphTypeBusinessServiceIF dagService;

  @Autowired
  private UndirectedGraphTypeBusinessServiceIF      undirectedService;

  @Autowired
  private BusinessEdgeTypeBusinessServiceIF         bEdgeService;

  @Autowired
  private ConceptEdgeTypeBusinessServiceIF          cEdgeService;

  @Override
  public GraphTypeDTO toDTO(EdgeType graphType)
  {
    return graphType.toDTO();
  }

  @Override
  public List<EdgeType> getGraphTypes(String... typeCodes)
  {
    List<EdgeType> result = new ArrayList<EdgeType>();

    result.addAll(ServerHierarchyType.getAll().stream().filter(t -> typeCodes == null || ArrayUtils.contains(typeCodes, t.getCode())).collect(Collectors.toList()));

    result.addAll(this.dagService.getAll(typeCodes));

    result.addAll(this.undirectedService.getAll(typeCodes));
    result.addAll(this.bEdgeService.getAll());
    result.addAll(this.cEdgeService.getAll());

    return result;
  }

  @Override
  public <T extends EdgeType> T getByCodeOrThrow(TypeInfo info)
  {
    return this.getByCodeOrThrow(info.getTypeClass().getCode(), info.getTypeCode());
  }

  @SuppressWarnings("unchecked")
  @Override
  public <T extends EdgeType> T getByCodeOrThrow(String relationshipType, String code)
  {
    if (relationshipType != null)
    {
      if (relationshipType.equals(TypeClass.UNDIRECTED_GRAPH.getCode()) || relationshipType.equals(UndirectedGraphType.CLASS))
      {
        return (T) this.undirectedService.getByCode(code).orElseThrow(() -> {
          throw new ProgrammingErrorException("Unable to find undirected graph with the code [" + code + "]");
        });
      }
      else if (relationshipType.equals(TypeClass.DAG.getCode()) || relationshipType.equals(DirectedAcyclicGraphType.CLASS))
      {
        return (T) this.dagService.getByCode(code).orElseThrow(() -> {
          throw new ProgrammingErrorException("Unable to find undirected graph with the code [" + code + "]");
        });
      }
      else if (relationshipType.equals(TypeClass.HIERARCHY.getCode()))
      {
        return (T) ServerHierarchyType.get(code);
      }
      else if (relationshipType.equals(TypeClass.BUSINESS_EDGE.getCode()))
      {
        return (T) this.bEdgeService.getByCodeOrThrow(code);
      }
      else if (relationshipType.equals(TypeClass.CONCEPT_EDGE.getCode()))
      {
        return (T) this.cEdgeService.getByCodeOrThrow(code);
      }
      else
      {
        return (T) com.runwaysdk.business.Business.get(relationshipType, code);
      }
    }

    return (T) ServerHierarchyType.get(code);
  }
  
  @Override
  public <T extends EdgeType> Optional<T> getByCode(TypeInfo info)
  {
    return this.getByCode(info.getTypeClass().getCode(), info.getTypeCode());
  }

  @SuppressWarnings("unchecked")
  @Override
  public <T extends EdgeType> Optional<T> getByCode(String relationshipType, String code)
  {
    if (relationshipType != null)
    {
      if (relationshipType.equals(TypeClass.UNDIRECTED_GRAPH.getCode()) || relationshipType.equals(UndirectedGraphType.CLASS))
      {
        return (Optional<T>) this.undirectedService.getByCode(code);
      }
      else if (relationshipType.equals(TypeClass.DAG.getCode()) || relationshipType.equals(DirectedAcyclicGraphType.CLASS))
      {
        return (Optional<T>) this.dagService.getByCode(code);
      }
      else if (relationshipType.equals(TypeClass.HIERARCHY.getCode()))
      {
        return Optional.ofNullable((T) ServerHierarchyType.get(code, false));
      }
      else if (relationshipType.equals(TypeClass.BUSINESS_EDGE.getCode()))
      {
        return (Optional<T>) this.bEdgeService.getByCode(code);
      }
      else if (relationshipType.equals(TypeClass.CONCEPT_EDGE.getCode()))
      {
        return (Optional<T>) this.cEdgeService.getByCode(code);
      }
      else
      {
        throw new UnsupportedOperationException("Unknown relationship type [" + relationshipType + "]");
      }
    }

    return Optional.ofNullable((T) ServerHierarchyType.get(code, false));
  }

  @SuppressWarnings("unchecked")
  @Override
  public <T extends EdgeType> T resolve(GraphTypeReference ref)
  {
    return (T) getByCodeOrThrow(ref.typeCode, ref.code);
  }

}
