#version 150

// Untextured legacy geometry in the position / colour format (see legacy_ff.fsh).

#moj_import <fog.glsl>

in vec3 Position;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;

out float vertexDistance;
out float eyeDepth;
out vec4 vertexColor;
out vec4 lightMapColor;
out vec4 overlayColor;
out vec4 texProj;

void main() {
    vec4 eye = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * eye;
    vertexDistance = fog_distance(ModelViewMat, Position, FogShape);
    eyeDepth = abs(eye.z);
    vertexColor = Color;
    lightMapColor = vec4(1.0);
    overlayColor = vec4(1.0);
    texProj = vec4(0.0, 0.0, 0.0, 1.0);
}
