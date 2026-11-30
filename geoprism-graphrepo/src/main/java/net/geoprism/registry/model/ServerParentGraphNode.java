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
package net.geoprism.registry.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;

import org.commongeoregistry.adapter.constants.DefaultAttribute;
import org.commongeoregistry.adapter.dataaccess.GeoObject;
import org.commongeoregistry.adapter.dataaccess.ParentTreeNode;
import org.commongeoregistry.adapter.dataaccess.TreeNode;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.geoprism.registry.DateFormatter;
import net.geoprism.registry.conversion.ServerGeoObjectStrategyIF;
import net.geoprism.registry.graph.DataSource;
import net.geoprism.registry.service.business.DataSourceBusinessServiceIF;
import net.geoprism.registry.service.business.GeoObjectBusinessServiceIF;
import net.geoprism.registry.service.business.EdgeTypeBusinessServiceIF;
import net.geoprism.registry.service.business.ServiceFactory;

public class ServerParentGraphNode extends ServerGraphNode
{
  private List<ServerParentGraphNode> parents;

  /**
   * 
   * 
   * @param geoObject
   * @param graphType
   * @param source
   *          TODO
   * @param date
   *          TODO
   */
  public ServerParentGraphNode(ServerGeoObjectIF geoObject, GraphType graphType, Date startDate, Date endDate, String oid, String uid, DataSource source)
  {
    super(geoObject, graphType, startDate, endDate, oid, uid, source);

    this.parents = Collections.synchronizedList(new LinkedList<ServerParentGraphNode>());
  }

  /**
   * Returns the parents of the {@link ServerGeoObjectIF} of this
   * {@link ServerParentGraphNode}
   * 
   * @return parents of the {@link ServerGeoObjectIF} of this
   *         {@link ServerParentGraphNode}
   */
  public List<ServerParentGraphNode> getParents()
  {
    return this.parents;
  }

  /**
   * Locates and returns parents who are of the given ServerGeoObjectIFType.
   * 
   * @param typeCode
   * @return
   */
  public List<ServerParentGraphNode> findParentOfType(String typeCode)
  {
    List<ServerParentGraphNode> ret = new ArrayList<ServerParentGraphNode>();

    if (this.parents != null)
    {
      for (ServerParentGraphNode parent : parents)
      {
        if (parent.getGeoObject().getType().getCode().equals(typeCode))
        {
          ret.add(parent);
        }
        else
        {
          List<ServerParentGraphNode> parentOfParent = parent.findParentOfType(typeCode);

          ret.addAll(parentOfParent);
        }
      }
    }

    return ret;
  }

  /**
   * Add a parent to the current node.
   * 
   * @param parents
   */
  public void addParent(ServerParentGraphNode parents)
  {
    this.parents.add(parents);
  }

  private boolean isEndDateSame(ServerParentGraphNode oNode)
  {
    if (this.getEndDate() == null && oNode.getEndDate() == null)
    {
      return true;
    }

    if (this.getEndDate() == null && oNode.getEndDate() != null || this.getEndDate() != null && oNode.getEndDate() == null)
    {
      return false;
    }

    return this.getEndDate().equals(oNode.getEndDate());
  }

  public boolean isSame(ServerParentGraphNode oNode, ServerGeoObjectIF exclude)
  {
    if (!this.getStartDate().equals(oNode.getStartDate()) || !this.isEndDateSame(oNode))
    {
      return false;
    }

    ServerParentGraphNode root = this.getRoot(exclude);
    ServerParentGraphNode oRoot = oNode.getRoot(exclude);

    if (root != null && oRoot != null)
    {
      String code = root.getGeoObject().getCode();
      String oCode = oRoot.getGeoObject().getCode();

      if (!code.equals(oCode))
      {
        return false;
      }
    }
    else if (root == null && oRoot != null)
    {
      return false;
    }
    else if (root != null && oRoot == null)
    {
      return false;
    }

    return true;
  }

  private ServerParentGraphNode getRoot(ServerGeoObjectIF exclude)
  {
    ServerGeoObjectIF root = this.getGeoObject();

    if (root.getCode().equals(exclude.getCode()) && this.parents.size() > 0)
    {
      return this.parents.get(0).getRoot(exclude);
    }

    return this;
  }

  @Override
  public JsonObject toJSON()
  {
    JsonObject json = super.toJSON();

    JsonArray jaParents = new JsonArray();
    for (int i = 0; i < this.parents.size(); ++i)
    {
      ServerParentGraphNode parent = this.parents.get(i);

      jaParents.add(parent.toJSON());
    }

    json.add(ParentTreeNode.JSON_PARENTS, jaParents);

    return json;
  }

  public static ServerParentGraphNode fromJSON(JsonObject jo)
  {
    ServerGeoObjectIF goif = null;

    if (jo.has(TreeNode.JSON_GEO_OBJECT))
    {
      GeoObject go = GeoObject.fromJSON(ServiceFactory.getAdapter(), jo.get(TreeNode.JSON_GEO_OBJECT).toString());

      ServerGeoObjectType type = ServerGeoObjectType.get(go.getType().getCode());
      GeoObjectBusinessServiceIF service = ServiceFactory.getBean(GeoObjectBusinessServiceIF.class);
      ServerGeoObjectStrategyIF strategy = service.getStrategy(type);
      goif = strategy.constructFromGeoObject(go, false);
    }

    GraphType graphType = null;

    if (jo.has("graphType"))
    {
      String graphCode = jo.get("graphType").getAsString();
      String graphTypeClass = jo.get("graphTypeClass").getAsString();

      EdgeTypeBusinessServiceIF service = ServiceFactory.getBean(EdgeTypeBusinessServiceIF.class);

      graphType = service.getByCodeOrThrow(graphTypeClass, graphCode);
    }

    Date startDate = null;

    if (jo.has("startDate"))
    {
      startDate = DateFormatter.parseDate(jo.get("startDate").getAsString());
    }

    Date endDate = null;

    if (jo.has("endDate"))
    {
      endDate = DateFormatter.parseDate(jo.get("startDate").getAsString());
    }

    String oid = null;

    if (jo.has("oid"))
    {
      oid = jo.get("oid").getAsString();
    }

    String uid = jo.has("uid") ? jo.get("uid").getAsString() : null;

    DataSource source = null;

    if (jo.has(DefaultAttribute.DATA_SOURCE.getName()))
    {
      String code = jo.get(DefaultAttribute.DATA_SOURCE.getName()).getAsString();

      source = ServiceFactory.getBean(DataSourceBusinessServiceIF.class).getByCode(code).orElse(null);
    }

    ServerParentGraphNode node = new ServerParentGraphNode(goif, graphType, startDate, endDate, oid, uid, source);

    if (jo.has(ParentTreeNode.JSON_PARENTS))
    {
      JsonArray jaParents = jo.get(ParentTreeNode.JSON_PARENTS).getAsJsonArray();

      for (int i = 0; i < jaParents.size(); ++i)
      {
        node.addParent(ServerParentGraphNode.fromJSON(jaParents.get(i).getAsJsonObject()));
      }
    }

    return node;
  }

}
