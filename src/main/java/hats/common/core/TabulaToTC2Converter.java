package hats.common.core;

import com.google.gson.Gson;
import ichun.common.core.techne.TC2Info;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import us.ichun.module.tabula.common.project.ProjectInfo;
import us.ichun.module.tabula.common.project.TechneConverter;
import us.ichun.module.tabula.common.project.components.CubeGroup;
import us.ichun.module.tabula.common.project.components.CubeInfo;

public class TabulaToTC2Converter {
   private static final String SHAPE_TYPE = "d9e621f7-957f-4b77-b1ae-20dcd0da7751";
   private static final String NULL_TYPE = "3b3bb6e5-2f8b-4bbd-8dbb-478b67762fd0";

   public static TC2Info readHatModel(File file) {
      TC2Info info = TC2Info.readTechneFile(file);
      if (info != null && hasRenderableGeometry(info)) {
         return info;
      }

      TC2Info tabula = readTabulaHat(file);
      return tabula != null ? tabula : info;
   }

   public static boolean hasRenderableGeometry(TC2Info info) {
      if (info == null || info.Techne.Models == null) {
         return false;
      } else {
         for(TC2Info.Model model : info.Techne.Models) {
            if (model != null && model.Model != null && model.Model.Geometry != null && geometryHasShapes(model.Model.Geometry)) {
               return true;
            }
         }

         return false;
      }
   }

   private static boolean geometryHasShapes(TC2Info.Group geometry) {
      if (geometry.Shape != null && geometry.Shape.length > 0) {
         return true;
      } else if (geometry.Null != null) {
         for(TC2Info.Null nul : geometry.Null) {
            if (nul.Children != null && geometryHasShapes(nul.Children)) {
               return true;
            }
         }
      }

      return false;
   }

   private static TC2Info readTabulaHat(File file) {
      ZipFile zipFile = null;

      try {
         zipFile = new ZipFile(file);
         ZipEntry modelEntry = null;
         InputStream textureStream = null;

         Enumeration<? extends ZipEntry> entries = zipFile.entries();

         while(entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            if (!entry.isDirectory()) {
               if (entry.getName().endsWith(".json") && modelEntry == null) {
                  modelEntry = entry;
               }

               if (entry.getName().endsWith(".png") && textureStream == null) {
                  textureStream = zipFile.getInputStream(entry);
               }
            }
         }

         if (modelEntry == null) {
            return null;
         }

         String json = new String(readEntryBytes(zipFile, modelEntry), "UTF-8");
         if (!json.contains("\"cubes\"") || !json.contains("\"textureWidth\"")) {
            return null;
         }

         ProjectInfo project = (ProjectInfo)(new Gson()).fromJson(json, ProjectInfo.class);
         if (project == null || project.cubes == null) {
            return null;
         }

         TC2Info info = new TC2Info();
         info.Techne.Version = "2.2";
         info.Techne.Author = "NotZeuX";
         info.Techne.Name = project.modelName != null ? project.modelName : file.getName();
         info.Techne.createNewModelArray(1);
         TC2Info.Model model = info.Techne.Models[0];
         double[] scale = project.scale != null ? project.scale : new double[]{(double)1.0F, (double)1.0F, (double)1.0F};
         model.Model.GlScale = trimDouble(scale[0]) + "," + trimDouble(scale[1]) + "," + trimDouble(scale[2]);
         model.Model.Name = info.Techne.Name;
         model.Model.TextureSize = project.textureWidth + "," + project.textureHeight;
         model.Model.texture = "texture.png";
         if (textureStream != null) {
            model.Model.image = ImageIO.read(textureStream);
            textureStream.close();
         }

         int shapeId = 1;
         shapeId = convertCubes(model.Model.Geometry, project.cubes, shapeId);
         if (project.cubeGroups != null) {
            for(CubeGroup group : project.cubeGroups) {
               shapeId = convertCubeGroup(model.Model.Geometry, group, shapeId);
            }
         }

         return hasRenderableGeometry(info) ? info : null;
      } catch (Exception var12) {
         return null;
      } finally {
         if (zipFile != null) {
            try {
               zipFile.close();
            } catch (Exception var11) {
            }
         }

      }
   }

   private static int convertCubeGroup(TC2Info.Group geometry, CubeGroup group, int shapeId) {
      if (group.cubes != null) {
         shapeId = convertCubes(geometry, group.cubes, shapeId);
      }

      if (group.cubeGroups != null) {
         for(CubeGroup childGroup : group.cubeGroups) {
            shapeId = convertCubeGroup(geometry, childGroup, shapeId);
         }
      }

      return shapeId;
   }

   private static int convertCubes(TC2Info.Group geometry, ArrayList<CubeInfo> cubes, int shapeId) {
      for(CubeInfo cube : cubes) {
         shapeId = convertCube(geometry, cube, shapeId);
      }

      return shapeId;
   }

   private static int convertCube(TC2Info.Group geometry, CubeInfo cube, int shapeId) {
      ArrayList<CubeInfo> children = cube.getChildren();
      if (children != null && !children.isEmpty()) {
         geometry.extendNullArray();
         TC2Info.Null nul = geometry.Null[geometry.Null.length - 1];
         nul.Type = NULL_TYPE;
         nul.Name = cube.name != null ? cube.name : "group";
         nul.Position = formatVector(cube.position[0], cube.position[1], cube.position[2]);
         nul.Rotation = formatRotationToTechne(cube.rotation[0], cube.rotation[1], cube.rotation[2]);
         shapeId = addShape(nul.Children, cube, shapeId, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D);

         for(CubeInfo child : children) {
            shapeId = convertCube(nul.Children, child, shapeId);
         }
      } else {
         shapeId = addShape(geometry, cube, shapeId, cube.position[0], cube.position[1], cube.position[2], cube.rotation[0], cube.rotation[1], cube.rotation[2]);
      }

      return shapeId;
   }

   private static int addShape(TC2Info.Group geometry, CubeInfo cube, int shapeId, double posX, double posY, double posZ, double rotX, double rotY, double rotZ) {
      TC2Info.Shape[] oldShapes = geometry.Shape;
      geometry.createNewShapeArray(oldShapes.length + 1);

      for(int i = 0; i < oldShapes.length; ++i) {
         geometry.Shape[i] = oldShapes[i];
      }

      TC2Info.Shape shape = geometry.Shape[geometry.Shape.length - 1];
      shape.Id = shapeId++;
      shape.Type = SHAPE_TYPE;
      shape.Name = cube.name != null ? cube.name : "cube";
      shape.IsDecorative = "False";
      shape.IsFixed = "False";
      shape.IsMirrored = cube.txMirror ? "True" : "False";
      shape.Position = formatVector(posX, posY, posZ);
      shape.Offset = formatVector(cube.offset[0], cube.offset[1], cube.offset[2]);
      shape.Rotation = rotX == 0.0D && rotY == 0.0D && rotZ == 0.0D ? "0,0,0" : formatRotationToTechne(rotX, rotY, rotZ);
      shape.Size = cube.dimensions[0] + "," + cube.dimensions[1] + "," + cube.dimensions[2];
      shape.TextureOffset = cube.txOffset[0] + "," + cube.txOffset[1];
      return shapeId;
   }

   private static String formatRotationToTechne(double degX, double degY, double degZ) {
      TechneConverter.Rotation tabulaRot = TechneConverter.Rotation.createFromDegrees(degX, degY, degZ);
      TechneConverter.Rotation techneRot = TechneConverter.toTechne(tabulaRot);
      return trimDouble(techneRot.getRadiansX()) + "," + trimDouble(techneRot.getRadiansY()) + "," + trimDouble(techneRot.getRadiansZ());
   }

   private static String formatVector(double x, double y, double z) {
      return trimDouble(x) + "," + trimDouble(y) + "," + trimDouble(z);
   }

   private static String trimDouble(double value) {
      if (value == (double)((long)value)) {
         return Long.toString((long)value);
      } else {
         String s = Double.toString(value);
         return s.contains(".") ? s.replaceAll("0+$", "").replaceAll("\\.$", "") : s;
      }
   }

   private static byte[] readEntryBytes(ZipFile zipFile, ZipEntry entry) throws Exception {
      InputStream in = zipFile.getInputStream(entry);
      byte[] buffer = new byte[4096];
      int read;
      int total = 0;
      byte[] data = new byte[(int)entry.getSize() > 0 ? (int)entry.getSize() : 4096];

      while((read = in.read(buffer)) >= 0) {
         if (total + read > data.length) {
            byte[] bigger = new byte[total + read + 4096];
            System.arraycopy(data, 0, bigger, 0, total);
            data = bigger;
         }

         System.arraycopy(buffer, 0, data, total, read);
         total += read;
      }

      in.close();
      if (total == data.length) {
         return data;
      } else {
         byte[] trimmed = new byte[total];
         System.arraycopy(data, 0, trimmed, 0, total);
         return trimmed;
      }
   }
}
