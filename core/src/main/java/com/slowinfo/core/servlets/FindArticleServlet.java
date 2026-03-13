package com.slowinfo.core.servlets;

import com.day.cq.search.PredicateGroup;
import com.day.cq.search.Query;
import com.day.cq.search.QueryBuilder;
import com.day.cq.search.result.Hit;
import com.day.cq.search.result.SearchResult;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.api.resource.ResourceResolverFactory;
import org.apache.sling.api.resource.ValueMap;
import org.apache.sling.api.servlets.HttpConstants;
import org.apache.sling.api.servlets.ServletResolverConstants;
import org.apache.sling.api.servlets.SlingAllMethodsServlet;
import org.json.JSONArray;
import org.json.JSONObject;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import javax.jcr.Session;
import javax.servlet.Servlet;
import javax.servlet.ServletException;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@Component(service = Servlet.class,
        property = {
                "sling.servlet.paths=/bin/quickinfo/search",
                "sling.servlet.methods=GET",
                "sling.servlet.extensions=json"
        })
public class FindArticleServlet extends SlingAllMethodsServlet {

    @Reference
    private QueryBuilder queryBuilder;

    @Reference
    private ResourceResolverFactory resolverFactory;

    @Override
    protected void doGet(SlingHttpServletRequest request, SlingHttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");

        String keyword = request.getParameter("q");

        if (keyword == null || keyword.trim().isEmpty()) {
            response.getWriter().write("Query parameter 'q' is required.");
            return;
        }

        Map<String, Object> serviceMap = new HashMap<>();
        serviceMap.put(ResourceResolverFactory.SUBSERVICE, "content-reader");

        JSONArray articles = new JSONArray();

        try (ResourceResolver resolver =
                     resolverFactory.getServiceResourceResolver(serviceMap)) {

            Session session = resolver.adaptTo(Session.class);

            Map<String, String> map = new HashMap<>();

            map.put("path", "/content/quickinfo/en/news");
            map.put("type", "cq:Page");

            map.put("group.p.or", "true");

            map.put("group.1_property", "jcr:content/jcr:title");
            map.put("group.1_property.value", "%" + keyword + "%");
            map.put("group.1_property.operation", "like");

            map.put("group.2_property", "jcr:content/subtitle");
            map.put("group.2_property.value", "%" + keyword + "%");
            map.put("group.2_property.operation", "like");

            map.put("orderby", "@jcr:content/publishDate");
            map.put("orderby.sort", "desc");

            map.put("p.limit", "10");

            Query query = queryBuilder.createQuery(
                    PredicateGroup.create(map),
                    session
            );

            SearchResult result = query.getResult();

            for (Hit hit : result.getHits()) {

                Resource resource = hit.getResource();
                Resource content = resource.getChild("jcr:content");

                if (content != null) {

                    ValueMap props = content.getValueMap();

                    JSONObject article = new JSONObject();

                    article.put("path", hit.getPath());
                    article.put("title", props.get("jcr:title", ""));
                    article.put("subtitle", props.get("subtitle", ""));

                    articles.put(article);
                }
            }

        } catch (Exception e) {
            response.getWriter().write("Error: " + e.getMessage());
        }

        response.getWriter().write(articles.toString());
    }
}