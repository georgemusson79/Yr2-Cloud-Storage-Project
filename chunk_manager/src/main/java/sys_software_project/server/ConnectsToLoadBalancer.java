package sys_software_project.server;

import sys_software_project.ClientType;

public interface ConnectsToLoadBalancer {

    public ClientType getClientType();
}
