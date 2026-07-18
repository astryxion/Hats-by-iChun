package hats.client.render;

import ichun.common.core.techne.model.ModelRendererTechne;
import ichun.common.core.techne.model.ModelTechne2;
import ichun.common.core.techne.model.components.ComponentCircularArray;
import ichun.common.core.techne.model.components.ComponentGroup;
import ichun.common.core.techne.model.components.ComponentLinearArray;
import ichun.common.core.techne.model.components.GroupModels;
import ichun.common.core.techne.model.components.ModelPart;
import net.minecraft.client.model.ModelBox;

public final class HatPreviewHelper {
   private static final float MODEL_SCALE = 0.0625F;
   private static final float PREVIEW_RADIUS = 0.5F;

   private HatPreviewHelper() {
   }

   public static PreviewTransform getPreviewTransform(ModelTechne2 model) {
      Bounds bounds = new Bounds();

      for(ModelPart part : model.modelParts) {
         Matrix transform = new Matrix();
         transform.scale(part.scaleX, part.scaleY, part.scaleZ);
         addGroupBounds(part.models, transform, bounds);
      }

      if (!bounds.valid) {
         return new PreviewTransform(1.0F, 0.0F, 0.0F, 0.0F);
      }

      float centerX = (bounds.minX + bounds.maxX) * 0.5F;
      float centerY = (bounds.minY + bounds.maxY) * 0.5F;
      float centerZ = (bounds.minZ + bounds.maxZ) * 0.5F;
      float radius = bounds.getRadius(centerX, centerY, centerZ);
      float scale = radius > 1.0E-4F ? PREVIEW_RADIUS / radius : 1.0F;
      scale = Math.max(0.05F, Math.min(scale, 4.0F));

      // HatRendererHelper flips X/Y and places the wearable origin at Y=1.
      return new PreviewTransform(scale, centerX, centerY - 1.0F, -centerZ);
   }

   private static void addGroupBounds(GroupModels models, Matrix transform, Bounds bounds) {
      for(ComponentCircularArray component : models.componentCircularArray) {
         Matrix groupTransform = getGroupTransform(transform, component);

         for(int i = 0; i < component.count; ++i) {
            Matrix arrayTransform = new Matrix(groupTransform);
            arrayTransform.rotateY((float)Math.toRadians(360.0F / (float)component.count * (float)i));
            arrayTransform.translate(component.radius * MODEL_SCALE, 0.0F, 0.0F);
            addGroupBounds(component.groupModels, arrayTransform, bounds);
         }
      }

      for(ModelRendererTechne renderer : models.models) {
         Matrix rendererTransform = new Matrix(transform);
         rendererTransform.translate(renderer.rotationPointX * MODEL_SCALE, renderer.rotationPointY * MODEL_SCALE, renderer.rotationPointZ * MODEL_SCALE);
         rendererTransform.rotateY(renderer.rotateAngleY);
         rendererTransform.rotateZ(renderer.rotateAngleZ);
         rendererTransform.rotateX(renderer.rotateAngleX);

         for(Object object : renderer.cubeList) {
            ModelBox box = (ModelBox)object;
            addBoxBounds(box, rendererTransform, bounds);
         }
      }

      for(ComponentLinearArray component : models.componentLinearArray) {
         Matrix groupTransform = getGroupTransform(transform, component);

         for(int x = 0; x < component.countX; ++x) {
            for(int y = 0; y < component.countY; ++y) {
               for(int z = 0; z < component.countZ; ++z) {
                  Matrix arrayTransform = new Matrix(groupTransform);
                  arrayTransform.translate(component.spaceX * (float)x * MODEL_SCALE, component.spaceY * (float)y * MODEL_SCALE, component.spaceZ * (float)z * MODEL_SCALE);
                  addGroupBounds(component.groupModels, arrayTransform, bounds);
               }
            }
         }
      }

      for(ComponentGroup component : models.componentGroup) {
         addGroupBounds(component.groupModels, getGroupTransform(transform, component), bounds);
      }
   }

   private static Matrix getGroupTransform(Matrix parent, ComponentGroup component) {
      Matrix transform = new Matrix(parent);
      transform.translate(component.posX * MODEL_SCALE, component.posY * MODEL_SCALE, component.posZ * MODEL_SCALE);
      transform.rotateY(component.rotationY);
      transform.rotateZ(component.rotationZ);
      transform.rotateX(component.rotationX);
      return transform;
   }

   private static void addBoxBounds(ModelBox box, Matrix transform, Bounds bounds) {
      float minX = box.posX1 * MODEL_SCALE;
      float minY = box.posY1 * MODEL_SCALE;
      float minZ = box.posZ1 * MODEL_SCALE;
      float maxX = box.posX2 * MODEL_SCALE;
      float maxY = box.posY2 * MODEL_SCALE;
      float maxZ = box.posZ2 * MODEL_SCALE;

      for(int x = 0; x < 2; ++x) {
         for(int y = 0; y < 2; ++y) {
            for(int z = 0; z < 2; ++z) {
               bounds.include(transform, x == 0 ? minX : maxX, y == 0 ? minY : maxY, z == 0 ? minZ : maxZ);
            }
         }
      }
   }

   public static final class PreviewTransform {
      public final float scale;
      public final float offsetX;
      public final float offsetY;
      public final float offsetZ;

      private PreviewTransform(float scale, float offsetX, float offsetY, float offsetZ) {
         this.scale = scale;
         this.offsetX = offsetX;
         this.offsetY = offsetY;
         this.offsetZ = offsetZ;
      }
   }

   private static final class Bounds {
      private boolean valid;
      private float minX;
      private float minY;
      private float minZ;
      private float maxX;
      private float maxY;
      private float maxZ;

      private void include(Matrix transform, float x, float y, float z) {
         float transformedX = transform.m00 * x + transform.m01 * y + transform.m02 * z + transform.m03;
         float transformedY = transform.m10 * x + transform.m11 * y + transform.m12 * z + transform.m13;
         float transformedZ = transform.m20 * x + transform.m21 * y + transform.m22 * z + transform.m23;

         if (!this.valid) {
            this.valid = true;
            this.minX = this.maxX = transformedX;
            this.minY = this.maxY = transformedY;
            this.minZ = this.maxZ = transformedZ;
         } else {
            this.minX = Math.min(this.minX, transformedX);
            this.minY = Math.min(this.minY, transformedY);
            this.minZ = Math.min(this.minZ, transformedZ);
            this.maxX = Math.max(this.maxX, transformedX);
            this.maxY = Math.max(this.maxY, transformedY);
            this.maxZ = Math.max(this.maxZ, transformedZ);
         }
      }

      private float getRadius(float centerX, float centerY, float centerZ) {
         float halfX = (this.maxX - this.minX) * 0.5F;
         float halfY = (this.maxY - this.minY) * 0.5F;
         float halfZ = (this.maxZ - this.minZ) * 0.5F;
         return (float)Math.sqrt((double)(halfX * halfX + halfY * halfY + halfZ * halfZ));
      }
   }

   private static final class Matrix {
      private float m00 = 1.0F;
      private float m01;
      private float m02;
      private float m03;
      private float m10;
      private float m11 = 1.0F;
      private float m12;
      private float m13;
      private float m20;
      private float m21;
      private float m22 = 1.0F;
      private float m23;

      private Matrix() {
      }

      private Matrix(Matrix other) {
         this.m00 = other.m00;
         this.m01 = other.m01;
         this.m02 = other.m02;
         this.m03 = other.m03;
         this.m10 = other.m10;
         this.m11 = other.m11;
         this.m12 = other.m12;
         this.m13 = other.m13;
         this.m20 = other.m20;
         this.m21 = other.m21;
         this.m22 = other.m22;
         this.m23 = other.m23;
      }

      private void translate(float x, float y, float z) {
         this.m03 += this.m00 * x + this.m01 * y + this.m02 * z;
         this.m13 += this.m10 * x + this.m11 * y + this.m12 * z;
         this.m23 += this.m20 * x + this.m21 * y + this.m22 * z;
      }

      private void scale(float x, float y, float z) {
         this.m00 *= x;
         this.m10 *= x;
         this.m20 *= x;
         this.m01 *= y;
         this.m11 *= y;
         this.m21 *= y;
         this.m02 *= z;
         this.m12 *= z;
         this.m22 *= z;
      }

      private void rotateX(float angle) {
         float sin = (float)Math.sin((double)angle);
         float cos = (float)Math.cos((double)angle);
         float old01 = this.m01;
         float old11 = this.m11;
         float old21 = this.m21;
         this.m01 = old01 * cos + this.m02 * sin;
         this.m11 = old11 * cos + this.m12 * sin;
         this.m21 = old21 * cos + this.m22 * sin;
         this.m02 = this.m02 * cos - old01 * sin;
         this.m12 = this.m12 * cos - old11 * sin;
         this.m22 = this.m22 * cos - old21 * sin;
      }

      private void rotateY(float angle) {
         float sin = (float)Math.sin((double)angle);
         float cos = (float)Math.cos((double)angle);
         float old00 = this.m00;
         float old10 = this.m10;
         float old20 = this.m20;
         this.m00 = old00 * cos - this.m02 * sin;
         this.m10 = old10 * cos - this.m12 * sin;
         this.m20 = old20 * cos - this.m22 * sin;
         this.m02 = old00 * sin + this.m02 * cos;
         this.m12 = old10 * sin + this.m12 * cos;
         this.m22 = old20 * sin + this.m22 * cos;
      }

      private void rotateZ(float angle) {
         float sin = (float)Math.sin((double)angle);
         float cos = (float)Math.cos((double)angle);
         float old00 = this.m00;
         float old10 = this.m10;
         float old20 = this.m20;
         this.m00 = old00 * cos + this.m01 * sin;
         this.m10 = old10 * cos + this.m11 * sin;
         this.m20 = old20 * cos + this.m21 * sin;
         this.m01 = this.m01 * cos - old00 * sin;
         this.m11 = this.m11 * cos - old10 * sin;
         this.m21 = this.m21 * cos - old20 * sin;
      }
   }
}
