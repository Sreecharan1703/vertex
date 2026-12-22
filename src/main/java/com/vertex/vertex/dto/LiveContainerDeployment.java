package com.vertex.vertex.dto;

public record LiveContainerDeployment(String deploymentId,
                                      String containerName,
                                      String imageTag,
                                      int hostPort,
                                      int containerPort) {
}
