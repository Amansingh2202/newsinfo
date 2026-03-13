package com.slowinfo.core.servlets;

import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.api.resource.ResourceResolverFactory;
import org.apache.sling.api.servlets.HttpConstants;
import org.apache.sling.api.servlets.ServletResolverConstants;
import org.apache.sling.api.servlets.SlingAllMethodsServlet;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import javax.jcr.Node;
import javax.jcr.Session;
import javax.servlet.Servlet;
import javax.servlet.ServletException;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@Component(
        service = Servlet.class,
        property = {
                ServletResolverConstants.SLING_SERVLET_PATHS + "=/bin/slowinfo/archive",
                ServletResolverConstants.SLING_SERVLET_METHODS + "=" + HttpConstants.METHOD_POST
        }
)

public class  ArticleArchiveServlet extends SlingAllMethodsServlet {

    @Reference
    private ResourceResolverFactory resolverFactory;

    @Override
    protected void doPost(SlingHttpServletRequest request, SlingHttpServletResponse response)
            throws ServletException, IOException {

        String articlePath = request.getParameter("articlePath");

        if (articlePath == null || articlePath.isEmpty()) {
            response.getWriter().write("Article path missing");
            return;
        }

        Map<String, Object> serviceMap = new HashMap<>();
        serviceMap.put(ResourceResolverFactory.SUBSERVICE, "content-writer");

        try (ResourceResolver resolver =
                     resolverFactory.getServiceResourceResolver(serviceMap)) {

            Session session = resolver.adaptTo(Session.class);

            String articleName =
                    articlePath.substring(articlePath.lastIndexOf("/") + 1);

            String archiveRoot =
                    "/content/slowinfo/en/news/archive";

            String destinationPath =
                    archiveRoot + "/" + articleName;

            /* Create archive folder if it does not exist */
            if (!session.nodeExists(archiveRoot)) {

                Node newsNode =
                        session.getNode("/content/slowinfo/en/news");

                newsNode.addNode("archive", "sling:OrderedFolder");

                session.save();
            }

            /* Move article */
            session.move(articlePath, destinationPath);

            session.save();

            response.getWriter().write("Article archived successfully");

        } catch (Exception e) {

            response.getWriter().write(
                    "Error archiving article: " + e.getMessage());
        }
    }
}